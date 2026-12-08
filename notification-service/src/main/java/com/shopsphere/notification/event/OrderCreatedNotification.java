package com.shopsphere.notification.event;

import java.math.BigDecimal;
import java.util.List;

public record OrderCreatedNotification(
        Long orderId,
        String customerEmail,
        String status,
        BigDecimal totalAmount,
        String createdAt,
        List<Item> items
) {
    public record Item(
            Long productId,
            String productName,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal subtotal
    ) {
    }
}