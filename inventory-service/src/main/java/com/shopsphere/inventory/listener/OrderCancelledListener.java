package com.shopsphere.inventory.listener;

import com.shopsphere.inventory.event.OrderCancelledEvent;
import com.shopsphere.inventory.service.InventoryService;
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
    private final InventoryService inventoryService;

    public OrderCancelledListener(
            JsonMapper jsonMapper,
            InventoryService inventoryService
    ) {
        this.jsonMapper = jsonMapper;
        this.inventoryService = inventoryService;
    }

    @KafkaListener(
            topics = "orders.cancelled",
            groupId = "shopsphere-inventory"
    )
    public void onOrderCancelled(String message) {
        try {
            OrderCancelledEvent event =
                    jsonMapper.readValue(message, OrderCancelledEvent.class);

            inventoryService.releaseOrder(event);
            logger.info("Stock released for order {}", event.orderId());
        } catch (Exception exception) {
            logger.error("Could not release stock", exception);
            throw new IllegalStateException(exception);
        }
    }
}