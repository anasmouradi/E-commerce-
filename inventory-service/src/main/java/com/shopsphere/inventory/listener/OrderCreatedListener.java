package com.shopsphere.inventory.listener;

import com.shopsphere.inventory.event.InventoryFailedEvent;
import com.shopsphere.inventory.event.InventoryReservedEvent;
import com.shopsphere.inventory.event.OrderCreatedEvent;
import com.shopsphere.inventory.service.InventoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class OrderCreatedListener {

    private static final Logger logger =
            LoggerFactory.getLogger(OrderCreatedListener.class);

    private final JsonMapper jsonMapper;
    private final InventoryService inventoryService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public OrderCreatedListener(
            JsonMapper jsonMapper,
            InventoryService inventoryService,
            KafkaTemplate<String, Object> kafkaTemplate
    ) {
        this.jsonMapper = jsonMapper;
        this.inventoryService = inventoryService;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(
            topics = "orders.created",
            groupId = "shopsphere-inventory"
    )
    public void onOrderCreated(String message) {
        OrderCreatedEvent event;

        try {
            event = jsonMapper.readValue(message, OrderCreatedEvent.class);
        } catch (Exception exception) {
            logger.error("Could not read order-created event", exception);
            throw new IllegalStateException(exception);
        }

        String key = String.valueOf(event.orderId());

        try {
            boolean reserved = inventoryService.reserveOrder(event);

            if (reserved) {
                kafkaTemplate.send(
                        "inventory.reserved",
                        key,
                        new InventoryReservedEvent(
                                event.orderId(),
                                event.customerEmail(),
                                event.totalAmount()
                        )
                );
                logger.info("Stock reserved for order {}", event.orderId());
            }
        } catch (ResponseStatusException failure) {
            // Échec métier (stock insuffisant, produit sans ligne de stock...)
            kafkaTemplate.send(
                    "inventory.failed",
                    key,
                    new InventoryFailedEvent(event.orderId(), failure.getReason())
            );
            logger.warn(
                    "Stock reservation failed for order {}: {}",
                    event.orderId(),
                    failure.getReason()
            );
        }
    }
}