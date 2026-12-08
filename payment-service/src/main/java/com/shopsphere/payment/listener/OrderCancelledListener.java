package com.shopsphere.payment.listener;

import com.shopsphere.payment.event.OrderCancelledEvent;
import com.shopsphere.payment.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class OrderCancelledListener {

    private static final Logger logger =
            LoggerFactory.getLogger(OrderCancelledListener.class);

    private final JsonMapper jsonMapper;
    private final PaymentService paymentService;

    public OrderCancelledListener(
            JsonMapper jsonMapper,
            PaymentService paymentService
    ) {
        this.jsonMapper = jsonMapper;
        this.paymentService = paymentService;
    }

    @KafkaListener(topics = "orders.cancelled")
    public void onOrderCancelled(String message) {
        try {
            OrderCancelledEvent event =
                    jsonMapper.readValue(message, OrderCancelledEvent.class);

            paymentService.cancelPendingPayment(event.orderId());
            logger.info("Pending payment cancelled for order {}", event.orderId());
        } catch (Exception exception) {
            logger.error("Could not cancel pending payment", exception);
            throw new IllegalStateException(exception);
        }
    }
}