package com.stockwise.inventory.sales;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * A product and quantity in the cart. There is deliberately no price here: the server
 * always uses its own, so a tampered request cannot change what is charged.
 */
public record CartLine(
        @NotNull Long productId,
        @NotNull @Min(1) @Max(10_000) Integer quantity) {
}
