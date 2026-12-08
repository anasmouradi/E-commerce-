package com.shopsphere.inventory.event;

public record InventoryFailedEvent(
        Long orderId,
        String reason
) {
}