package com.stockwise.inventory.stock;

/** Why a quantity changed. */
public enum MovementType {

    RECEIVE("Received"),
    SALE("Sold"),
    ADJUST_DAMAGE("Damaged"),
    ADJUST_EXPIRED("Expired"),
    ADJUST_CORRECTION("Count correction");

    private final String label;

    MovementType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Whether a user may choose this type on the adjustment form. */
    public boolean isAdjustment() {
        return this == ADJUST_DAMAGE || this == ADJUST_EXPIRED || this == ADJUST_CORRECTION;
    }
}
