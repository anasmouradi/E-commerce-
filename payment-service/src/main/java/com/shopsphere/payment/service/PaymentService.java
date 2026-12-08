package com.shopsphere.payment.service;

import com.shopsphere.payment.dto.PaymentResponse;
import com.shopsphere.payment.event.PaymentFailedEvent;
import com.shopsphere.payment.event.PaymentSucceededEvent;
import com.shopsphere.payment.model.Payment;
import com.shopsphere.payment.model.PaymentStatus;
import com.shopsphere.payment.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@Service
public class PaymentService {

    private static final String PAYMENT_SUCCEEDED_TOPIC = "payments.succeeded";
    private static final String PAYMENT_FAILED_TOPIC = "payments.failed";

    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public PaymentService(
            PaymentRepository paymentRepository,
            KafkaTemplate<String, Object> kafkaTemplate
    ) {
        this.paymentRepository = paymentRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional
    public void createPendingPayment(
            Long orderId,
            String customerEmail,
            BigDecimal amount
    ) {
        if (orderId == null || customerEmail == null || amount == null) {
            throw new IllegalArgumentException(
                    "Event is missing payment information"
            );
        }

        if (paymentRepository.existsByOrderId(orderId)) {
            return;
        }

        paymentRepository.save(new Payment(orderId, customerEmail, amount));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getByOrderId(Long orderId, String requesterEmail) {
        return PaymentResponse.from(findOwnedPayment(orderId, requesterEmail));
    }

    @Transactional
    public PaymentResponse confirmPayment(Long orderId, String requesterEmail) {
        Payment payment = findOwnedPayment(orderId, requesterEmail);

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment is not pending"
            );
        }

        payment.setStatus(PaymentStatus.SUCCEEDED);
        Payment saved = paymentRepository.save(payment);

        publishAfterCommit(
                PAYMENT_SUCCEEDED_TOPIC,
                saved.getOrderId().toString(),
                PaymentSucceededEvent.from(saved)
        );

        return PaymentResponse.from(saved);
    }

    /** Simule un paiement refusé : déclenche l'annulation de la commande. */
    @Transactional
    public PaymentResponse failPayment(Long orderId, String requesterEmail) {
        Payment payment = findOwnedPayment(orderId, requesterEmail);

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment is not pending"
            );
        }

        payment.setStatus(PaymentStatus.FAILED);
        Payment saved = paymentRepository.save(payment);

        publishAfterCommit(
                PAYMENT_FAILED_TOPIC,
                saved.getOrderId().toString(),
                PaymentFailedEvent.from(saved, "Payment declined")
        );

        return PaymentResponse.from(saved);
    }

    /** Une commande annulée ne doit plus pouvoir être payée. */
    @Transactional
    public void cancelPendingPayment(Long orderId) {
        paymentRepository.findByOrderId(orderId).ifPresent(payment -> {
            if (payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.FAILED);
                paymentRepository.save(payment);
            }
        });
    }

    private Payment findOwnedPayment(Long orderId, String requesterEmail) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found for order " + orderId
                ));

        if (!payment.getCustomerEmail().equalsIgnoreCase(requesterEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Payment not found for order " + orderId
            );
        }

        return payment;
    }

    private void publishAfterCommit(String topic, String key, Object payload) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            kafkaTemplate.send(topic, key, payload);
                        }
                    }
            );
        } else {
            kafkaTemplate.send(topic, key, payload);
        }
    }
}