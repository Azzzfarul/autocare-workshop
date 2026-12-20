package com.autocare.osgi.inventory.api;

import java.math.BigDecimal;

public class PurchaseOrderLine {

    private final Part part;
    private final BigDecimal unitCost;
    private int quantityOrdered;
    private int quantityReceived;

    public PurchaseOrderLine(Part part, int quantityOrdered, BigDecimal unitCost) {
        this.part = part;
        this.quantityOrdered = quantityOrdered;
        this.unitCost = unitCost;
    }

    public int outstanding() {
        return quantityOrdered - quantityReceived;
    }

    void topUp(int quantity) {
        quantityOrdered += quantity;
    }

    void receive(int quantity) {
        quantityReceived += quantity;
    }

    public Part getPart() { return part; }
    public BigDecimal getUnitCost() { return unitCost; }
    public int getQuantityOrdered() { return quantityOrdered; }
    public int getQuantityReceived() { return quantityReceived; }
}
