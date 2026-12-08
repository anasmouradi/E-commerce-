package com.shopsphere.cart.service;

import com.shopsphere.cart.client.ProductClient;
import com.shopsphere.cart.client.ProductClient.ProductDetails;
import com.shopsphere.cart.model.Cart;
import com.shopsphere.cart.model.CartItem;
import com.shopsphere.cart.repository.CartRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Objects;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final ProductClient productClient;

    public CartService(
            CartRepository cartRepository,
            ProductClient productClient
    ) {
        this.cartRepository = cartRepository;
        this.productClient = productClient;
    }

    public Cart getCart(String customerId) {
        validateCustomerId(customerId);

        return cartRepository.findById(customerId)
                .orElseGet(() -> new Cart(customerId));
    }

    public Cart addItem(
            String customerId,
            String authorizationHeader,
            Long productId,
            int quantity
    ) {
        validateCustomerId(customerId);

        if (productId == null || productId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "productId must be positive"
            );
        }

        if (quantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "quantity must be positive"
            );
        }

        ProductDetails product;

        try {
            product = productClient.getProduct(productId, authorizationHeader);
        } catch (ProductClient.ProductNotAvailableException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Could not retrieve the product from the product service"
            );
        }

        if (product == null || !product.active()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Active product not found"
            );
        }

        Cart cart = cartRepository.findById(customerId)
                .orElseGet(() -> new Cart(customerId));

        if (cart.getItems() == null) {
            cart.setItems(new ArrayList<>());
        }

        CartItem existingItem = cart.getItems().stream()
                .filter(item -> Objects.equals(item.getProductId(), productId))
                .findFirst()
                .orElse(null);

        if (existingItem == null) {
            cart.getItems().add(new CartItem(
                    product.id(),
                    product.name(),
                    product.price(),
                    quantity
            ));
        } else {
            existingItem.setQuantity(existingItem.getQuantity() + quantity);
            existingItem.setProductName(product.name());
            existingItem.setUnitPrice(product.price());
        }

        return cartRepository.save(cart);
    }

    public Cart updateItemQuantity(
            String customerId,
            Long productId,
            int quantity
    ) {
        validateCustomerId(customerId);

        if (quantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "quantity must be positive"
            );
        }

        Cart cart = cartRepository.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cart not found"
                ));

        CartItem item = cart.getItems().stream()
                .filter(cartItem ->
                        Objects.equals(cartItem.getProductId(), productId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found in cart"
                ));

        item.setQuantity(quantity);
        return cartRepository.save(cart);
    }

    public Cart removeItem(String customerId, Long productId) {
        validateCustomerId(customerId);

        Cart cart = cartRepository.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cart not found"
                ));

        boolean removed = cart.getItems().removeIf(
                item -> Objects.equals(item.getProductId(), productId)
        );

        if (!removed) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product not found in cart"
            );
        }

        return cartRepository.save(cart);
    }

    public Cart clearCart(String customerId) {
        validateCustomerId(customerId);

        Cart emptyCart = new Cart(customerId);
        emptyCart.setItems(new ArrayList<>());
        return cartRepository.save(emptyCart);
    }

    public void deleteCart(String customerId) {
        validateCustomerId(customerId);
        cartRepository.deleteById(customerId);
    }

    private void validateCustomerId(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "customerId is required"
            );
        }
    }
}