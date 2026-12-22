package com.stockwise.inventory.stock;

/** Result row of a "quantity per product" query. */
public record ProductQuantity(Long productId, Long quantity) {
}
