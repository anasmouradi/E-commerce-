package com.shopsphere.cart.controller;

import com.shopsphere.cart.model.Cart;
import com.shopsphere.cart.service.CartService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/carts")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping("/me")
    public Cart getMyCart(@AuthenticationPrincipal String customerEmail) {
        return cartService.getCart(customerEmail);
    }

    @PostMapping("/me/items")
    @ResponseStatus(HttpStatus.CREATED)
    public Cart addItem(
            @AuthenticationPrincipal String customerEmail,
            @RequestHeader("Authorization") String authorizationHeader,
            @Valid @RequestBody AddCartItemRequest request
    ) {
        return cartService.addItem(
                customerEmail,
                authorizationHeader,
                request.productId(),
                request.quantity()
        );
    }

    @DeleteMapping("/me/items/{productId}")
    public Cart removeItem(
            @AuthenticationPrincipal String customerEmail,
            @PathVariable Long productId
    ) {
        return cartService.removeItem(customerEmail, productId);
    }

    @DeleteMapping("/me/items")
    public Cart clearCart(@AuthenticationPrincipal String customerEmail) {
        return cartService.clearCart(customerEmail);
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMyCart(@AuthenticationPrincipal String customerEmail) {
        cartService.deleteCart(customerEmail);
    }

    public record AddCartItemRequest(
            @NotNull @Min(1) Long productId,
            @Min(1) int quantity
    ) {
    }
}