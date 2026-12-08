package com.shopsphere.order.service;

import com.shopsphere.order.client.CartClient;
import com.shopsphere.order.client.CartClient.CartData;
import com.shopsphere.order.client.CartClient.CartItemData;
import com.shopsphere.order.dto.AdminStatsResponse;
import com.shopsphere.order.dto.OrderResponse;
import com.shopsphere.order.event.OrderCancelledEvent;
import com.shopsphere.order.event.OrderCreatedEvent;
import com.shopsphere.order.event.PaymentSucceededEvent;
import com.shopsphere.order.model.CustomerOrder;
import com.shopsphere.order.model.OrderItem;
import com.shopsphere.order.model.OrderStatus;
import com.shopsphere.order.repository.CustomerOrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class OrderService {

    private static final String ORDER_CREATED_TOPIC = "orders.created";
    private static final String ORDER_CANCELLED_TOPIC = "orders.cancelled";

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            OrderStatus.PENDING, Set.of(OrderStatus.CANCELLED),
            OrderStatus.PAID, Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, Set.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.SHIPPED, Set.of(OrderStatus.DELIVERED)
    );

    private static final Set<OrderStatus> REVENUE_STATUSES = EnumSet.of(
            OrderStatus.PAID,
            OrderStatus.CONFIRMED,
            OrderStatus.SHIPPED,
            OrderStatus.DELIVERED
    );

    private final CustomerOrderRepository orderRepository;
    private final CartClient cartClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public OrderService(
            CustomerOrderRepository orderRepository,
            CartClient cartClient,
            KafkaTemplate<String, Object> kafkaTemplate
    ) {
        this.orderRepository = orderRepository;
        this.cartClient = cartClient;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional
    public OrderResponse createOrder(String authorizationHeader) {
        CartData cart = cartClient.getMyCart(authorizationHeader);

        if (cart == null || cart.items() == null || cart.items().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot create an order from an empty cart"
            );
        }

        CustomerOrder order = new CustomerOrder(cart.customerId());

        for (CartItemData cartItem : cart.items()) {
            order.addItem(new OrderItem(
                    cartItem.productId(),
                    cartItem.productName(),
                    cartItem.unitPrice(),
                    cartItem.quantity()
            ));
        }

        order.calculateTotal();

        CustomerOrder savedOrder = orderRepository.save(order);

        publishAfterCommit(
                ORDER_CREATED_TOPIC,
                savedOrder.getId().toString(),
                OrderCreatedEvent.from(savedOrder)
        );

        // Si cet appel échoue, la transaction est annulée et aucun événement n'est publié.
        cartClient.clearMyCart(authorizationHeader);

        return OrderResponse.from(savedOrder);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersForCustomer(String customerEmail) {
        return orderRepository
                .findByCustomerEmailOrderByCreatedAtDesc(customerEmail)
                .stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listAllOrders(OrderStatus status) {
        List<CustomerOrder> orders = status == null
                ? orderRepository.findAllByOrderByCreatedAtDesc()
                : orderRepository.findByStatusOrderByCreatedAtDesc(status);

        return orders.stream().map(OrderResponse::from).toList();
    }

    @Transactional
    public OrderResponse updateStatus(Long orderId, OrderStatus newStatus) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found: " + orderId
                ));

        Set<OrderStatus> allowed =
                ALLOWED_TRANSITIONS.getOrDefault(order.getStatus(), Set.of());

        if (!allowed.contains(newStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transition " + order.getStatus() + " -> " + newStatus
                            + " is not allowed"
            );
        }

        order.setStatus(newStatus);
        CustomerOrder saved = orderRepository.save(order);

        if (newStatus == OrderStatus.CANCELLED) {
            publishAfterCommit(
                    ORDER_CANCELLED_TOPIC,
                    saved.getId().toString(),
                    OrderCancelledEvent.from(saved, "Annulée par un administrateur")
            );
        }

        return OrderResponse.from(saved);
    }

    /** Annulation déclenchée par la saga (stock indisponible, paiement refusé). */
    @Transactional
    public void cancelFromSaga(Long orderId, String reason) {
        Optional<CustomerOrder> found = orderRepository.findById(orderId);

        if (found.isEmpty()) {
            return;
        }

        CustomerOrder order = found.get();

        if (order.getStatus() != OrderStatus.PENDING) {
            return;
        }

        order.setStatus(OrderStatus.CANCELLED);
        CustomerOrder saved = orderRepository.save(order);

        publishAfterCommit(
                ORDER_CANCELLED_TOPIC,
                saved.getId().toString(),
                OrderCancelledEvent.from(saved, reason)
        );
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        List<CustomerOrder> orders = orderRepository.findAll();

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (OrderStatus status : OrderStatus.values()) {
            byStatus.put(status.name(), 0L);
        }
        orders.forEach(order -> byStatus.merge(order.getStatus().name(), 1L, Long::sum));

        BigDecimal revenue = orders.stream()
                .filter(order -> REVENUE_STATUSES.contains(order.getStatus()))
                .map(CustomerOrder::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long customers = orders.stream()
                .map(order -> order.getCustomerEmail().toLowerCase())
                .distinct()
                .count();

        Map<Long, AdminStatsResponse.TopProduct> sold = new HashMap<>();
        for (CustomerOrder order : orders) {
            if (order.getStatus() == OrderStatus.CANCELLED) {
                continue;
            }
            for (OrderItem item : order.getItems()) {
                sold.merge(
                        item.getProductId(),
                        new AdminStatsResponse.TopProduct(
                                item.getProductId(),
                                item.getProductName(),
                                item.getQuantity(),
                                item.getSubtotal()
                        ),
                        (a, b) -> new AdminStatsResponse.TopProduct(
                                a.productId(),
                                a.productName(),
                                a.quantitySold() + b.quantitySold(),
                                a.revenue().add(b.revenue())
                        )
                );
            }
        }

        List<AdminStatsResponse.TopProduct> topProducts = sold.values().stream()
                .sorted(Comparator.comparingLong(
                        AdminStatsResponse.TopProduct::quantitySold).reversed())
                .limit(5)
                .toList();

        return new AdminStatsResponse(
                orders.size(),
                byStatus.getOrDefault(OrderStatus.PENDING.name(), 0L),
                customers,
                revenue,
                byStatus,
                topProducts
        );
    }

    @Transactional
    public void markOrderPaid(PaymentSucceededEvent event) {
        if (event == null
                || event.orderId() == null
                || !"SUCCEEDED".equals(event.status())) {
            throw new IllegalArgumentException("Invalid payment event");
        }

        CustomerOrder order = orderRepository.findById(event.orderId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found: " + event.orderId()
                ));

        // Une commande annulée ou déjà traitée ne repasse jamais en PAID.
        if (order.getStatus() != OrderStatus.PENDING) {
            return;
        }

        if (!order.getCustomerEmail().equalsIgnoreCase(event.customerEmail())
                || order.getTotalAmount().compareTo(event.amount()) != 0) {
            throw new IllegalArgumentException(
                    "Payment data does not match the order"
            );
        }

        order.setStatus(OrderStatus.PAID);
        orderRepository.save(order);
    }

    private void publishAfterCommit(String topic, String key, Object payload) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            kafkaTemplate.send(topic, key, payload);
                        }
                    }
            );
        } else {
            kafkaTemplate.send(topic, key, payload);
        }
    }
}