package com.shopsphere.order.controller;

import com.shopsphere.order.dto.AdminStatsResponse;
import com.shopsphere.order.dto.OrderResponse;
import com.shopsphere.order.model.OrderStatus;
import com.shopsphere.order.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        return orderService.createOrder(authorizationHeader);
    }

    @GetMapping("/me")
    public List<OrderResponse> getMyOrders(Authentication authentication) {
        return orderService.getOrdersForCustomer(authentication.getName());
    }

    @GetMapping("/admin")
    public List<OrderResponse> listAllOrders(
            @RequestParam(required = false) OrderStatus status
    ) {
        return orderService.listAllOrders(status);
    }

    @GetMapping("/admin/stats")
    public AdminStatsResponse getStats() {
        return orderService.getStats();
    }

    @PutMapping("/admin/{orderId}/status")
    public OrderResponse updateStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdateStatusRequest request
    ) {
        return orderService.updateStatus(orderId, request.status());
    }

    public record UpdateStatusRequest(@NotNull OrderStatus status) {
    }
}