package com.shopsphere.inventory.event;

import java.math.BigDecimal;

public record InventoryReservedEvent(
        Long orderId,
        String customerEmail,
        BigDecimal totalAmount
) {
}