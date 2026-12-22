package com.stockwise.inventory.sales;

import com.stockwise.inventory.product.Product;
import com.stockwise.inventory.stock.StockBatch;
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

/**
 * One line of a bill, taken from one batch.
 *
 * <p>The name and price are copied at the time of sale, so renaming a product or
 * changing its price later does not rewrite old bills.
 */
@Entity
@Table(name = "sale_items")
public class SaleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id")
    private Sale sale;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id")
    private StockBatch batch;

    @Column(nullable = false, length = 100)
    private String productName;

    @Column(nullable = false)
    private int qty;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    /** Required by JPA. */
    protected SaleItem() {
    }

    SaleItem(Sale sale, StockBatch batch, int qty) {
        this.sale = sale;
        this.batch = batch;
        this.product = batch.getProduct();
        this.productName = product.getName();
        this.unitPrice = product.getSellingPrice();
        this.qty = qty;
    }

    public BigDecimal getLineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(qty));
    }

    public Product getProduct() {
        return product;
    }

    public StockBatch getBatch() {
        return batch;
    }

    public String getProductName() {
        return productName;
    }

    public int getQty() {
        return qty;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }
}
