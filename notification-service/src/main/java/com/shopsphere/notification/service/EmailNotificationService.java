package com.shopsphere.notification.service;

import com.shopsphere.notification.event.OrderCreatedNotification;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private final JavaMailSender mailSender;

    public EmailNotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendOrderCreatedEmail(OrderCreatedNotification event) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(event.customerEmail());
        message.setSubject("ShopSphere - confirmation de commande #" + event.orderId());
        message.setText(buildEmailBody(event));

        mailSender.send(message);
    }

    private String buildEmailBody(OrderCreatedNotification event) {
        StringBuilder body = new StringBuilder();

        body.append("Bonjour,\n\n");
        body.append("Votre commande ShopSphere a bien été créée.\n\n");
        body.append("Numéro de commande : ").append(event.orderId()).append("\n");
        body.append("Statut : ").append(event.status()).append("\n");
        body.append("Montant total : ").append(event.totalAmount()).append("\n\n");
        body.append("Merci pour votre achat.\n");
        body.append("L'équipe ShopSphere");

        return body.toString();
    }
}