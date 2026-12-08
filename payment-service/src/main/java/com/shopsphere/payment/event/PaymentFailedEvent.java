package com.shopsphere.payment.event;

import com.shopsphere.payment.model.Payment;

import java.math.BigDecimal;

public record PaymentFailedEvent(
        Long paymentId,
        Long orderId,
        String customerEmail,
        BigDecimal amount,
        String reason
) {

    public static PaymentFailedEvent from(Payment payment, String reason) {
        return new PaymentFailedEvent(
                payment.getId(),
                payment.getOrderId(),
                payment.getCustomerEmail(),
                payment.getAmount(),
                reason
        );
    }
}