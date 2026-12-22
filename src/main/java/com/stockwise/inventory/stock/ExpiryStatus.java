package com.stockwise.inventory.stock;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** How close a batch is to its expiry date, with the colour used to show it. */
public enum ExpiryStatus {

    EXPIRED("Expired", "text-bg-danger"),
    /** Expires within 7 days. */
    THIS_WEEK("Within 7 days", "text-bg-warning"),
    /** Expires within 30 days. */
    THIS_MONTH("Within 30 days", "text-bg-info"),
    FRESH("Fresh", "text-bg-success"),
    NO_EXPIRY("No expiry", "text-bg-secondary");

    private final String label;
    private final String badgeClass;

    ExpiryStatus(String label, String badgeClass) {
        this.label = label;
        this.badgeClass = badgeClass;
    }

    public static ExpiryStatus of(LocalDate expiryDate, LocalDate today) {
        if (expiryDate == null) {
            return NO_EXPIRY;
        }
        long days = ChronoUnit.DAYS.between(today, expiryDate);
        if (days < 0) {
            return EXPIRED;
        }
        if (days <= 7) {
            return THIS_WEEK;
        }
        return days <= 30 ? THIS_MONTH : FRESH;
    }

    public String getLabel() {
        return label;
    }

    public String getBadgeClass() {
        return badgeClass;
    }
}
