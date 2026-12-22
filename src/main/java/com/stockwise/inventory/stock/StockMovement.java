package com.stockwise.inventory.stock;

import com.stockwise.inventory.product.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * A permanent record of one quantity change: who did what, when and why.
 *
 * <p>Rows are only ever added, never edited, so they form the audit trail.
 */
@Entity
@Table(name = "stock_movements")
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id")
    private StockBatch batch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MovementType type;

    /** Positive when stock comes in, negative when it goes out. */
    @Column(nullable = false)
    private int qtyDelta;

    @Column(length = 200)
    private String note;

    @Column(nullable = false, length = 30)
    private String username;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    /** Required by JPA. */
    protected StockMovement() {
    }

    StockMovement(StockBatch batch, MovementType type, int qtyDelta, String note, String username,
                  LocalDateTime createdAt) {
        this.product = batch.getProduct();
        this.batch = batch;
        this.type = type;
        this.qtyDelta = qtyDelta;
        this.note = note;
        this.username = username;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public StockBatch getBatch() {
        return batch;
    }

    public MovementType getType() {
        return type;
    }

    public int getQtyDelta() {
        return qtyDelta;
    }

    public String getNote() {
        return note;
    }

    public String getUsername() {
        return username;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
