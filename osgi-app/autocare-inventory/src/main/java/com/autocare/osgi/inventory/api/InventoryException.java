package com.autocare.osgi.inventory.api;

/** Thrown when an inventory business rule is broken (not enough stock, part does not fit, wrong PO status...). */
public class InventoryException extends RuntimeException {

    public InventoryException(String message) {
        super(message);
    }
}
