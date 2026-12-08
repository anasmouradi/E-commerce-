package com.shopsphere.notification.listener;

import com.shopsphere.notification.event.OrderCreatedNotification;
import com.shopsphere.notification.service.EmailNotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class OrderCreatedListener {

    private static final Logger logger =
            LoggerFactory.getLogger(OrderCreatedListener.class);

    private final JsonMapper jsonMapper;
    private final EmailNotificationService emailNotificationService;

    public OrderCreatedListener(
            JsonMapper jsonMapper,
            EmailNotificationService emailNotificationService
    ) {
        this.jsonMapper = jsonMapper;
        this.emailNotificationService = emailNotificationService;
    }

    @KafkaListener(topics = "orders.created")
    public void onOrderCreated(String message) {
        try {
            OrderCreatedNotification event =
                    jsonMapper.readValue(message, OrderCreatedNotification.class);

            emailNotificationService.sendOrderCreatedEmail(event);
            logger.info("Order confirmation email sent for order {}", event.orderId());
        } catch (Exception exception) {
            logger.error("Could not process order-created event", exception);
            throw new IllegalStateException(exception);
        }
    }
}