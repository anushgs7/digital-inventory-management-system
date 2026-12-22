package com.stockwise.inventory.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Input of the add and edit product forms. */
public class ProductForm {

    @NotBlank(message = "Enter a name")
    @Size(max = 100)
    private String name;

    @NotNull(message = "Scan or type a barcode")
    @Pattern(regexp = "\\s*\\S{3,64}\\s*", message = "3 to 64 characters without spaces")
    private String barcode;

    @Size(max = 50)
    private String category;

    @NotNull(message = "Enter the cost price")
    @DecimalMin("0.00")
    @Digits(integer = 8, fraction = 2, message = "At most 8 digits and 2 decimals")
    private BigDecimal costPrice;

    @NotNull(message = "Enter the selling price")
    @DecimalMin("0.01")
    @Digits(integer = 8, fraction = 2, message = "At most 8 digits and 2 decimals")
    private BigDecimal sellingPrice;

    @Min(0)
    @Max(1_000_000)
    private int reorderLevel = 5;

    /** Fills the form from an existing product, for editing. */
    public static ProductForm from(Product product) {
        ProductForm form = new ProductForm();
        form.name = product.getName();
        form.barcode = product.getBarcode();
        form.category = product.getCategory();
        form.costPrice = product.getCostPrice();
        form.sellingPrice = product.getSellingPrice();
        form.reorderLevel = product.getReorderLevel();
        return form;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public void setCostPrice(BigDecimal costPrice) {
        this.costPrice = costPrice;
    }

    public BigDecimal getSellingPrice() {
        return sellingPrice;
    }

    public void setSellingPrice(BigDecimal sellingPrice) {
        this.sellingPrice = sellingPrice;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }
}
