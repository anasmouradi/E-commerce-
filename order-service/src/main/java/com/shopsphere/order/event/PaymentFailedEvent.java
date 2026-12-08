package com.shopsphere.order.event;

import java.math.BigDecimal;

public record PaymentFailedEvent(
        Long paymentId,
        Long orderId,
        String customerEmail,
        BigDecimal amount,
        String reason
) {
}