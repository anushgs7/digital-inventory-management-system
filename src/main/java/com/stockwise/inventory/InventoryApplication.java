package com.stockwise.inventory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of StockWise.
 *
 * <p>The code is organised by feature. Each package owns its entities, repositories,
 * services and controllers:
 * <ul>
 *   <li>{@code config} - security, application settings and first-run data</li>
 *   <li>{@code common} - exceptions and helpers shared by all features</li>
 *   <li>{@code user} - accounts and roles</li>
 *   <li>{@code product} - the product catalogue</li>
 *   <li>{@code stock} - batches, expiry and every stock change</li>
 *   <li>{@code sales} - billing and receipts</li>
 *   <li>{@code dashboard} - the summary page</li>
 * </ul>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class InventoryApplication {

    public static void main(String[] args) {
        SpringApplication.run(InventoryApplication.class, args);
    }
}
