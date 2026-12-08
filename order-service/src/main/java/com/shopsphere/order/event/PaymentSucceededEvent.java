package com.shopsphere.order.event;

import java.math.BigDecimal;

public record PaymentSucceededEvent(
        Long paymentId,
        Long orderId,
        String customerEmail,
        BigDecimal amount,
        String status
) {
}