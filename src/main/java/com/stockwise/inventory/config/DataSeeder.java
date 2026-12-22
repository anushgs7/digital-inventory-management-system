package com.stockwise.inventory.config;

import com.stockwise.inventory.product.Product;
import com.stockwise.inventory.product.ProductForm;
import com.stockwise.inventory.product.ProductRepository;
import com.stockwise.inventory.product.ProductService;
import com.stockwise.inventory.sales.BillingService;
import com.stockwise.inventory.sales.CartLine;
import com.stockwise.inventory.stock.StockService;
import com.stockwise.inventory.user.Role;
import com.stockwise.inventory.user.UserRepository;
import com.stockwise.inventory.user.UserService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prepares an empty database on startup.
 *
 * <p>It always makes sure an {@code owner} account exists. With {@code app.demo-data}
 * it also adds sample staff, products, batches (some expired or about to) and a few
 * sales, so that a demonstration has something to show. Existing data is left alone.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppProperties properties;
    private final UserRepository users;
    private final UserService userService;
    private final ProductRepository products;
    private final ProductService productService;
    private final StockService stockService;
    private final BillingService billingService;
    private final Clock clock;

    public DataSeeder(AppProperties properties, UserRepository users, UserService userService,
                      ProductRepository products, ProductService productService, StockService stockService,
                      BillingService billingService, Clock clock) {
        this.properties = properties;
        this.users = users;
        this.userService = userService;
        this.products = products;
        this.productService = productService;
        this.stockService = stockService;
        this.billingService = billingService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() == 0) {
            createUser("owner", properties.ownerPassword(), Role.OWNER, "APP_OWNER_PASSWORD");
        }
        if (properties.demoData() && products.count() == 0) {
            seedDemoData();
        }
    }

    /** Refuses to create an account with a missing or short password. */
    private void createUser(String username, String password, Role role, String setting) {
        if (password.length() < 8) {
            throw new IllegalStateException("Set " + setting + " to a password of at least 8 characters.");
        }
        userService.create(username, password, role);
        log.info("Created the '{}' account", username);
    }

    private void seedDemoData() {
        if (!users.existsByUsername("manager")) {
            createUser("manager", properties.demoPassword(), Role.INVENTORY_MANAGER, "APP_DEMO_PASSWORD");
        }
        if (!users.existsByUsername("cashier")) {
            createUser("cashier", properties.demoPassword(), Role.CASHIER, "APP_DEMO_PASSWORD");
        }

        List<Long> ids = new ArrayList<>();
        // name, barcode, category, cost, price, reorder level, quantity, days until expiry
        ids.add(add("Toned Milk 500ml", "8900000000012", "Dairy", "24", "28", 10, 30, 3));
        ids.add(add("Curd 400g", "8900000000029", "Dairy", "30", "38", 8, 20, 6));
        ids.add(add("Paneer 200g", "8900000000036", "Dairy", "70", "90", 5, 4, 12));
        ids.add(add("Brown Bread", "8900000000043", "Bakery", "32", "45", 6, 15, 4));
        ids.add(add("Butter Biscuits", "8900000000050", "Snacks", "18", "25", 10, 60, 120));
        ids.add(add("Potato Chips", "8900000000067", "Snacks", "15", "20", 15, 80, 90));
        ids.add(add("Instant Noodles", "8900000000074", "Packaged food", "11", "14", 20, 100, 180));
        ids.add(add("Tomato Ketchup 500g", "8900000000081", "Packaged food", "85", "110", 5, 18, 240));
        ids.add(add("Basmati Rice 1kg", "8900000000098", "Staples", "95", "125", 10, 40, 365));
        ids.add(add("Wheat Flour 5kg", "8900000000104", "Staples", "210", "260", 5, 12, 150));
        ids.add(add("Sunflower Oil 1L", "8900000000111", "Staples", "125", "150", 8, 25, 300));
        ids.add(add("Orange Juice 1L", "8900000000128", "Beverages", "80", "110", 6, 14, 25));
        ids.add(add("Cola 750ml", "8900000000135", "Beverages", "32", "40", 12, 50, 200));
        ids.add(add("Paracetamol 500mg strip", "8900000000142", "Pharmacy", "14", "20", 10, 45, 500));
        ids.add(add("Cough Syrup 100ml", "8900000000159", "Pharmacy", "65", "95", 5, 3, 45));
        ids.add(add("Bath Soap", "8900000000166", "Personal care", "28", "36", 10, 70, null));

        // Older batches that are already past their date, waiting to be written off.
        LocalDate today = LocalDate.now(clock);
        stockService.addOpeningStock(ids.get(1), 6, today.minusDays(2), new BigDecimal("30"), "owner");
        stockService.addOpeningStock(ids.get(3), 3, today.minusDays(1), new BigDecimal("32"), "owner");

        billingService.checkout(List.of(new CartLine(ids.get(0), 4), new CartLine(ids.get(3), 2)), "cashier");
        billingService.checkout(List.of(new CartLine(ids.get(6), 10), new CartLine(ids.get(12), 2),
                new CartLine(ids.get(5), 3)), "cashier");
        billingService.checkout(List.of(new CartLine(ids.get(8), 2), new CartLine(ids.get(10), 1)), "cashier");
        log.info("Added demo products, stock and sales");
    }

    /** Creates one sample product with one batch. A {@code null} shelf life means no expiry. */
    private Long add(String name, String barcode, String category, String cost, String price,
                     int reorderLevel, int quantity, Integer daysToExpiry) {
        ProductForm form = new ProductForm();
        form.setName(name);
        form.setBarcode(barcode);
        form.setCategory(category);
        form.setCostPrice(new BigDecimal(cost).setScale(2, RoundingMode.UNNECESSARY));
        form.setSellingPrice(new BigDecimal(price).setScale(2, RoundingMode.UNNECESSARY));
        form.setReorderLevel(reorderLevel);
        Product product = productService.create(form);
        LocalDate expiry = daysToExpiry == null ? null : LocalDate.now(clock).plusDays(daysToExpiry);
        stockService.receive(product.getId(), quantity, expiry, form.getCostPrice(), "owner");
        return product.getId();
    }
}
