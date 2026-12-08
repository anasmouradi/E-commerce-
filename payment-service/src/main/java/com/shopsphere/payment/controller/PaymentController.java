package com.shopsphere.payment.controller;

import com.shopsphere.payment.dto.PaymentResponse;
import com.shopsphere.payment.service.PaymentService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/orders/{orderId}")
    public PaymentResponse getPaymentByOrderId(
            @PathVariable Long orderId,
            Authentication authentication
    ) {
        return paymentService.getByOrderId(orderId, authentication.getName());
    }

    @PostMapping("/orders/{orderId}/confirm")
    public PaymentResponse confirmPayment(
            @PathVariable Long orderId,
            Authentication authentication
    ) {
        return paymentService.confirmPayment(orderId, authentication.getName());
    }

    @PostMapping("/orders/{orderId}/fail")
    public PaymentResponse failPayment(
            @PathVariable Long orderId,
            Authentication authentication
    ) {
        return paymentService.failPayment(orderId, authentication.getName());
    }
}