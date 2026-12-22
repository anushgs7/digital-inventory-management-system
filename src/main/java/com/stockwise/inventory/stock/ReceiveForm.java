package com.stockwise.inventory.stock;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** Input of the "receive stock" form. */
public class ReceiveForm {

    @NotNull
    private Long productId;

    @NotNull(message = "Enter the quantity")
    @Min(value = 1, message = "At least 1")
    @Max(value = 100_000, message = "At most 100,000")
    private Integer quantity;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expiryDate;

    /** Ticked for goods that never expire. */
    private boolean noExpiry;

    @NotNull(message = "Enter the cost price")
    @DecimalMin("0.00")
    @Digits(integer = 8, fraction = 2, message = "At most 8 digits and 2 decimals")
    private BigDecimal costPrice;

    /**
     * Staff must either give a date or say that there is none, so that a forgotten
     * date does not silently make perishable goods "never expire".
     */
    @AssertTrue(message = "Enter the expiry date, or tick 'does not expire'")
    public boolean isExpiryGiven() {
        return noExpiry || expiryDate != null;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public boolean isNoExpiry() {
        return noExpiry;
    }

    public void setNoExpiry(boolean noExpiry) {
        this.noExpiry = noExpiry;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public void setCostPrice(BigDecimal costPrice) {
        this.costPrice = costPrice;
    }
}
