package com.shopsphere.payment.event;

import com.shopsphere.payment.model.Payment;

import java.math.BigDecimal;

public record PaymentSucceededEvent(
        Long paymentId,
        Long orderId,
        String customerEmail,
        BigDecimal amount,
        String status
) {

    public static PaymentSucceededEvent from(Payment payment) {
        return new PaymentSucceededEvent(
                payment.getId(),
                payment.getOrderId(),
                payment.getCustomerEmail(),
                payment.getAmount(),
                payment.getStatus().name()
        );
    }
}