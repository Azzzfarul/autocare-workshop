package com.autocare.osgi.inventory.api;

/** DRAFT -> ORDERED -> PARTIALLY_RECEIVED -> RECEIVED; DRAFT or ORDERED (nothing received) -> CANCELLED. */
public enum PurchaseOrderStatus {
    DRAFT, ORDERED, PARTIALLY_RECEIVED, RECEIVED, CANCELLED;

    public boolean isOpen() {
        return this == ORDERED || this == PARTIALLY_RECEIVED;
    }
}
