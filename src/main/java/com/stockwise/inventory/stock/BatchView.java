package com.stockwise.inventory.stock;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * A batch as shown on a page.
 *
 * @param daysLeft days until expiry, negative if expired, {@code null} if it never expires
 */
public record BatchView(Long id, Long productId, String productName, String barcode, int quantity,
                        LocalDate expiryDate, Long daysLeft, ExpiryStatus status, BigDecimal costPrice) {

    static BatchView of(StockBatch batch, LocalDate today) {
        LocalDate expiry = batch.getExpiryDate();
        return new BatchView(
                batch.getId(),
                batch.getProduct().getId(),
                batch.getProduct().getName(),
                batch.getProduct().getBarcode(),
                batch.getQtyRemaining(),
                expiry,
                expiry == null ? null : ChronoUnit.DAYS.between(today, expiry),
                ExpiryStatus.of(expiry, today),
                batch.getCostPrice());
    }
}
