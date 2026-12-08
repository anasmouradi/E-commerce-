package com.shopsphere.order.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record AdminStatsResponse(
        long totalOrders,
        long pendingOrders,
        long customers,
        BigDecimal revenue,
        Map<String, Long> ordersByStatus,
        List<TopProduct> topProducts
) {

    public record TopProduct(
            Long productId,
            String productName,
            long quantitySold,
            BigDecimal revenue
    ) {
    }
}