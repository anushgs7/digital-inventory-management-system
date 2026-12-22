package com.stockwise.inventory.product;

import com.stockwise.inventory.common.BusinessException;
import com.stockwise.inventory.common.NotFoundException;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The product catalogue. Quantities are handled by {@code StockService}, not here. */
@Service
@Transactional
public class ProductService {

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    /** Returns all products, or those matching the search text. */
    @Transactional(readOnly = true)
    public List<Product> search(String text) {
        return products.search(text == null ? "" : text.trim());
    }

    @Transactional(readOnly = true)
    public Product get(Long id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("Product not found"));
    }

    @Transactional(readOnly = true)
    public Optional<Product> findByBarcode(String barcode) {
        return products.findByBarcode(barcode.trim());
    }

    /**
     * Adds a product.
     *
     * @throws BusinessException if another product already uses the barcode
     */
    public Product create(ProductForm form) {
        if (products.existsByBarcode(form.getBarcode().trim())) {
            throw duplicateBarcode();
        }
        Product product = new Product();
        copy(form, product);
        return products.save(product);
    }

    /**
     * Updates a product. Old bills keep the price they were sold at.
     *
     * @throws BusinessException if another product already uses the barcode
     */
    public Product update(Long id, ProductForm form) {
        Product product = get(id);
        if (products.existsByBarcodeAndIdNot(form.getBarcode().trim(), id)) {
            throw duplicateBarcode();
        }
        copy(form, product);
        return product;
    }

    public void setActive(Long id, boolean active) {
        get(id).setActive(active);
    }

    private static BusinessException duplicateBarcode() {
        return new BusinessException("Another product already uses this barcode.");
    }

    private static void copy(ProductForm form, Product product) {
        product.setName(form.getName().trim());
        product.setBarcode(form.getBarcode().trim());
        String category = form.getCategory();
        product.setCategory(category == null || category.isBlank() ? null : category.trim());
        product.setCostPrice(form.getCostPrice());
        product.setSellingPrice(form.getSellingPrice());
        product.setReorderLevel(form.getReorderLevel());
    }
}
