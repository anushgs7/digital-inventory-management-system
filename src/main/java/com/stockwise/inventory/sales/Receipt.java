package com.stockwise.inventory.sales;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** A bill as printed. Batch details are merged, since the customer does not need them. */
public record Receipt(String billNo, LocalDateTime createdAt, String cashier, List<Line> lines, BigDecimal total) {

    public record Line(String name, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
    }
}
