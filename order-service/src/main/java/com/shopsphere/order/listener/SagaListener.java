package com.shopsphere.order.listener;

import com.shopsphere.order.event.InventoryFailedEvent;
import com.shopsphere.order.event.PaymentFailedEvent;
import com.shopsphere.order.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class SagaListener {

    private static final Logger logger =
            LoggerFactory.getLogger(SagaListener.class);

    private final JsonMapper jsonMapper;
    private final OrderService orderService;

    public SagaListener(JsonMapper jsonMapper, OrderService orderService) {
        this.jsonMapper = jsonMapper;
        this.orderService = orderService;
    }

    @KafkaListener(topics = "inventory.failed", groupId = "shopsphere-order-saga")
    public void onInventoryFailed(String message) {
        try {
            InventoryFailedEvent event =
                    jsonMapper.readValue(message, InventoryFailedEvent.class);

            orderService.cancelFromSaga(
                    event.orderId(),
                    "Stock indisponible : " + event.reason()
            );
            logger.info("Order {} cancelled: stock unavailable", event.orderId());
        } catch (Exception exception) {
            logger.error("Could not process inventory-failed event", exception);
            throw new IllegalStateException(exception);
        }
    }

    @KafkaListener(topics = "payments.failed", groupId = "shopsphere-order-saga")
    public void onPaymentFailed(String message) {
        try {
            PaymentFailedEvent event =
                    jsonMapper.readValue(message, PaymentFailedEvent.class);

            orderService.cancelFromSaga(
                    event.orderId(),
                    "Paiement refusé : " + event.reason()
            );
            logger.info("Order {} cancelled: payment failed", event.orderId());
        } catch (Exception exception) {
            logger.error("Could not process payment-failed event", exception);
            throw new IllegalStateException(exception);
        }
    }
}