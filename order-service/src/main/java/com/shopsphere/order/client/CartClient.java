package com.shopsphere.order.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

@Component
public class CartClient {

    private final RestClient restClient;

    public CartClient(
            @Value("${shopsphere.cart-service.url}") String cartServiceUrl
    ) {
        this.restClient = RestClient.builder()
                .baseUrl(cartServiceUrl)
                .build();
    }

    public CartData getMyCart(String authorizationHeader) {
        return restClient.get()
                .uri("/api/carts/me")
                .header("Authorization", authorizationHeader)
                .retrieve()
                .body(CartData.class);
    }

    public void clearMyCart(String authorizationHeader) {
        restClient.delete()
                .uri("/api/carts/me/items")
                .header("Authorization", authorizationHeader)
                .retrieve()
                .toBodilessEntity();
    }

    public record CartData(
            String customerId,
            List<CartItemData> items,
            BigDecimal total
    ) {
    }

    public record CartItemData(
            Long productId,
            String productName,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal subtotal
    ) {
    }
}