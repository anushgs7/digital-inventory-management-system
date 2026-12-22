package com.stockwise.inventory.user;

/** What a user is allowed to do. The URL rules live in {@code SecurityConfig}. */
public enum Role {

    /** Everything, including users and the money value of stock. */
    OWNER("Owner"),
    /** Products, receiving stock and adjustments. */
    INVENTORY_MANAGER("Inventory manager"),
    /** Billing and receipts only. */
    CASHIER("Cashier");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
