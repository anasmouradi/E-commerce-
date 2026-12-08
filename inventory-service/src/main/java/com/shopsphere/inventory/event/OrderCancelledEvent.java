package com.shopsphere.inventory.event;

import java.util.List;

public record OrderCancelledEvent(
        Long orderId,
        String reason,
        List<Item> items
) {

    public record Item(Long productId, int quantity) {
    }
}