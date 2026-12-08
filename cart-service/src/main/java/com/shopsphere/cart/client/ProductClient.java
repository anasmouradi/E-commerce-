package com.shopsphere.cart.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;

@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(
            RestClient.Builder restClientBuilder,
            @Value("${shopsphere.product-service.url}") String productServiceUrl
    ) {
        this.restClient = restClientBuilder
                .baseUrl(productServiceUrl)
                .build();
    }

    public ProductDetails getProduct(Long productId, String authorizationHeader) {
        try {
            return restClient.get()
                    .uri("/api/products/{id}", productId)
                    .header("Authorization", authorizationHeader)
                    .retrieve()
                    .body(ProductDetails.class);
        } catch (RestClientException exception) {
            throw new ProductNotAvailableException(
                    "Product " + productId
                            + " was not found or the product service is unavailable"
            );
        }
    }

    public record ProductDetails(
            Long id,
            String sku,
            String name,
            String description,
            BigDecimal price,
            String brand,
            String imageUrl,
            boolean active,
            Long categoryId,
            String categoryName
    ) {
    }

    public static class ProductNotAvailableException extends RuntimeException {
        public ProductNotAvailableException(String message) {
            super(message);
        }
    }
}