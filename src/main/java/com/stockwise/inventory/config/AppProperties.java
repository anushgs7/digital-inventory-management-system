package com.stockwise.inventory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings under the {@code app.} prefix in {@code application.yml}.
 *
 * @param shopName      name printed on the pages and receipts
 * @param currency      currency symbol shown before amounts
 * @param timezone      decides what "today" means for expiry dates and daily sales
 * @param ownerPassword password for the {@code owner} account created on first start
 * @param demoData      whether to fill an empty database with sample products and sales
 * @param demoPassword  password for the sample {@code manager} and {@code cashier} accounts
 */
@ConfigurationProperties("app")
public record AppProperties(
        @DefaultValue("StockWise") String shopName,
        @DefaultValue("₹") String currency,
        @DefaultValue("Asia/Kolkata") String timezone,
        @DefaultValue("") String ownerPassword,
        @DefaultValue("false") boolean demoData,
        @DefaultValue("") String demoPassword) {
}
