package com.stockwise.inventory.stock;

import com.stockwise.inventory.product.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.hibernate.annotations.Check;

/**
 * One delivery of a product, with its own expiry date and cost price.
 *
 * <p>The database refuses a negative quantity as a last line of defence.
 */
@Entity
@Table(name = "stock_batches")
@Check(constraints = "qty_remaining >= 0")
public class StockBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    /** {@code null} for goods that do not expire. */
    private LocalDate expiryDate;

    @Column(name = "qty_remaining", nullable = false)
    private int qtyRemaining;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal costPrice;

    @Column(nullable = false)
    private LocalDateTime receivedAt;

    /** Required by JPA. */
    protected StockBatch() {
    }

    StockBatch(Product product, LocalDate expiryDate, int quantity, BigDecimal costPrice, LocalDateTime receivedAt) {
        this.product = product;
        this.expiryDate = expiryDate;
        this.qtyRemaining = quantity;
        this.costPrice = costPrice;
        this.receivedAt = receivedAt;
    }

    /** Removes units from this batch. Only {@link StockService} calls this. */
    void take(int quantity) {
        if (quantity > qtyRemaining) {
            throw new IllegalStateException("Cannot take " + quantity + " from a batch of " + qtyRemaining);
        }
        qtyRemaining -= quantity;
    }

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public int getQtyRemaining() {
        return qtyRemaining;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }
}
