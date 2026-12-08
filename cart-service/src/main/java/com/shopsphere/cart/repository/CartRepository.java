package com.shopsphere.cart.repository;

import com.shopsphere.cart.model.Cart;
import org.springframework.data.repository.CrudRepository;

public interface CartRepository extends CrudRepository<Cart, String> {
}