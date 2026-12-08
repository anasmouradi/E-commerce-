package com.shopsphere.order.listener;

import com.shopsphere.order.event.PaymentSucceededEvent;
import com.shopsphere.order.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class PaymentSucceededListener {

    private static final Logger logger =
            LoggerFactory.getLogger(PaymentSucceededListener.class);

    private final JsonMapper jsonMapper;
    private final OrderService orderService;

    public PaymentSucceededListener(
            JsonMapper jsonMapper,
            OrderService orderService
    ) {
        this.jsonMapper = jsonMapper;
        this.orderService = orderService;
    }

    @KafkaListener(
            topics = "payments.succeeded",
            groupId = "shopsphere-order-payment-updates"
    )
    public void onPaymentSucceeded(String message) {
        try {
            PaymentSucceededEvent event =
                    jsonMapper.readValue(message, PaymentSucceededEvent.class);

            orderService.markOrderPaid(event);

            logger.info("Order {} marked as PAID", event.orderId());
        } catch (Exception exception) {
            logger.error("Could not process payment-succeeded event", exception);
            throw new IllegalStateException(exception);
        }
    }
}