package com.shopsphere.payment.listener;

import com.shopsphere.payment.event.InventoryReservedEvent;
import com.shopsphere.payment.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class InventoryReservedListener {

    private static final Logger logger =
            LoggerFactory.getLogger(InventoryReservedListener.class);

    private final JsonMapper jsonMapper;
    private final PaymentService paymentService;

    public InventoryReservedListener(
            JsonMapper jsonMapper,
            PaymentService paymentService
    ) {
        this.jsonMapper = jsonMapper;
        this.paymentService = paymentService;
    }

    @KafkaListener(topics = "inventory.reserved")
    public void onInventoryReserved(String message) {
        try {
            InventoryReservedEvent event =
                    jsonMapper.readValue(message, InventoryReservedEvent.class);

            paymentService.createPendingPayment(
                    event.orderId(),
                    event.customerEmail(),
                    event.totalAmount()
            );
            logger.info("Pending payment created for order {}", event.orderId());
        } catch (Exception exception) {
            logger.error("Could not create pending payment", exception);
            throw new IllegalStateException(exception);
        }
    }
}