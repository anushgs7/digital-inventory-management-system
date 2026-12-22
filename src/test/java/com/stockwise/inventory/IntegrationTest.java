package com.stockwise.inventory;

import com.stockwise.inventory.product.Product;
import com.stockwise.inventory.product.ProductForm;
import com.stockwise.inventory.product.ProductService;
import com.stockwise.inventory.stock.StockService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Base class for tests that run the whole application on an in-memory database.
 *
 * <p>The database is shared between tests, so each one creates its own products.
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class IntegrationTest {

    private static final AtomicInteger BARCODES = new AtomicInteger();

    @Autowired
    protected ProductService productService;

    @Autowired
    protected StockService stockService;

    @Autowired
    protected Clock clock;

    protected Product newProduct(String price) {
        int number = BARCODES.incrementAndGet();
        ProductForm form = new ProductForm();
        form.setName("Test product " + number);
        form.setBarcode("TEST-" + number);
        form.setCostPrice(new BigDecimal("5.00"));
        form.setSellingPrice(new BigDecimal(price));
        return productService.create(form);
    }

    protected LocalDate today() {
        return LocalDate.now(clock);
    }
}
