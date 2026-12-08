package com.shopsphere.order.event;

public record InventoryFailedEvent(
        Long orderId,
        String reason
) {
}