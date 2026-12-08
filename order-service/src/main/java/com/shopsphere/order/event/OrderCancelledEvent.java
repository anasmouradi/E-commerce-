package com.shopsphere.order.event;

import com.shopsphere.order.model.CustomerOrder;

import java.util.List;

public record OrderCancelledEvent(
        Long orderId,
        String reason,
        List<Item> items
) {

    public static OrderCancelledEvent from(CustomerOrder order, String reason) {
        List<Item> items = order.getItems().stream()
                .map(item -> new Item(item.getProductId(), item.getQuantity()))
                .toList();

        return new OrderCancelledEvent(order.getId(), reason, items);
    }

    public record Item(Long productId, int quantity) {
    }
}