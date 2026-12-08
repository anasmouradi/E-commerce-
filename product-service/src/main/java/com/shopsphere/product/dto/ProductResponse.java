package com.shopsphere.product.dto;

import java.math.BigDecimal;

public record ProductResponse(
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
) {}