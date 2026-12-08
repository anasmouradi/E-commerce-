package com.shopsphere.inventory.controller;

import com.shopsphere.inventory.model.InventoryItem;
import com.shopsphere.inventory.service.InventoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PutMapping("/products/{productId}")
    public InventoryItem setStock(
            @PathVariable Long productId,
            @Valid @RequestBody SetStockRequest request
    ) {
        return inventoryService.setStock(productId, request.quantity());
    }

    @GetMapping("/products/{productId}")
    public InventoryItem getStock(@PathVariable Long productId) {
        return inventoryService.getStock(productId);
    }

    public record SetStockRequest(@Min(0) int quantity) {
    }
}