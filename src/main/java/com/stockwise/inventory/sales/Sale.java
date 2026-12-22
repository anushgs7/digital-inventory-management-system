package com.stockwise.inventory.sales;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** A completed bill. Bills are never edited. */
@Entity
@Table(name = "sales")
public class Sale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Username of whoever made the bill. */
    @Column(nullable = false, length = 30)
    private String cashier;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<SaleItem> items = new ArrayList<>();

    /** Required by JPA. */
    protected Sale() {
    }

    Sale(String cashier, LocalDateTime createdAt) {
        this.cashier = cashier;
        this.createdAt = createdAt;
    }

    /** Adds a line and keeps the total up to date. */
    void addItem(SaleItem item) {
        items.add(item);
        total = total.add(item.getLineTotal());
    }

    /** Readable bill number, for example {@code INV-000042}. */
    public String getBillNo() {
        return billNo(id);
    }

    static String billNo(Long id) {
        return "INV-%06d".formatted(id);
    }

    public Long getId() {
        return id;
    }

    public String getCashier() {
        return cashier;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<SaleItem> getItems() {
        return items;
    }
}
