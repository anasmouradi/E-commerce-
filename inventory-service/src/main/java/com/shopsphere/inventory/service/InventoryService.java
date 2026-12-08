package com.shopsphere.inventory.service;

import com.shopsphere.inventory.event.OrderCancelledEvent;
import com.shopsphere.inventory.event.OrderCreatedEvent;
import com.shopsphere.inventory.model.InventoryItem;
import com.shopsphere.inventory.model.ReservationStatus;
import com.shopsphere.inventory.model.StockReservation;
import com.shopsphere.inventory.repository.InventoryItemRepository;
import com.shopsphere.inventory.repository.StockReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
@Transactional
public class InventoryService {

    private final InventoryItemRepository inventoryRepository;
    private final StockReservationRepository reservationRepository;

    public InventoryService(
            InventoryItemRepository inventoryRepository,
            StockReservationRepository reservationRepository
    ) {
        this.inventoryRepository = inventoryRepository;
        this.reservationRepository = reservationRepository;
    }

    public InventoryItem setStock(Long productId, int quantity) {
        if (productId == null || productId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "productId must be positive"
            );
        }

        if (quantity < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "quantity cannot be negative"
            );
        }

        InventoryItem item = inventoryRepository.findByProductId(productId)
                .orElseGet(() -> new InventoryItem(productId, quantity));

        item.setAvailableQuantity(quantity);
        return inventoryRepository.save(item);
    }

    @Transactional(readOnly = true)
    public InventoryItem getStock(Long productId) {
        return inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Stock not found for product " + productId
                ));
    }

    public void reserveStock(Long productId, int quantity) {
        if (quantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "quantity must be positive"
            );
        }

        InventoryItem item = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Stock not found for product " + productId
                ));

        if (item.getAvailableQuantity() < quantity) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient stock for product " + productId
            );
        }

        item.setAvailableQuantity(item.getAvailableQuantity() - quantity);
        inventoryRepository.save(item);
    }

    /**
     * Réserve le stock de toute la commande ou rien (transaction).
     * Retourne true si le stock est bien réservé pour cette commande.
     * Une exception ResponseStatusException signale un échec métier.
     */
    public boolean reserveOrder(OrderCreatedEvent event) {
        if (event == null || event.orderId() == null || event.items() == null) {
            throw new IllegalArgumentException("Invalid order-created event");
        }

        Optional<StockReservation> existing =
                reservationRepository.findByOrderId(event.orderId());

        if (existing.isPresent()) {
            // Message déjà traité (ou commande déjà annulée) : on ne touche pas au stock.
            return existing.get().getStatus() == ReservationStatus.RESERVED;
        }

        for (OrderCreatedEvent.Item item : event.items()) {
            reserveStock(item.productId(), item.quantity());
        }

        reservationRepository.save(
                new StockReservation(event.orderId(), ReservationStatus.RESERVED)
        );
        return true;
    }

    /** Remet le stock d'une commande annulée, une seule fois. */
    public void releaseOrder(OrderCancelledEvent event) {
        if (event == null || event.orderId() == null || event.items() == null) {
            throw new IllegalArgumentException("Invalid order-cancelled event");
        }

        Optional<StockReservation> existing =
                reservationRepository.findByOrderId(event.orderId());

        if (existing.isEmpty()) {
            // L'annulation arrive avant la réservation : on bloque toute réservation future.
            reservationRepository.save(
                    new StockReservation(event.orderId(), ReservationStatus.RELEASED)
            );
            return;
        }

        StockReservation reservation = existing.get();

        if (reservation.getStatus() == ReservationStatus.RELEASED) {
            return;
        }

        for (OrderCancelledEvent.Item item : event.items()) {
            inventoryRepository.findByProductId(item.productId()).ifPresent(stock -> {
                stock.setAvailableQuantity(
                        stock.getAvailableQuantity() + item.quantity()
                );
                inventoryRepository.save(stock);
            });
        }

        reservation.setStatus(ReservationStatus.RELEASED);
        reservationRepository.save(reservation);
    }
}