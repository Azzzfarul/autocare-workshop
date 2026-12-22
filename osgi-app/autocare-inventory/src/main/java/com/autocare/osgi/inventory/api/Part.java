package com.autocare.osgi.inventory.api;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A spare part in the store. Stock changes only through {@link InventoryService}; the stock rules are here
 * so they are the same wherever the part is used.
 */
public class Part {

    private final String partNumber;
    private final String name;
    private final String category;
    private final BigDecimal sellingPrice;
    private final int reorderLevel;
    private final int reorderQuantity;
    private final boolean universal;
    private final String preferredSupplier;
    private final List<Compatibility> compatibilities = new ArrayList<>();
    private BigDecimal unitCost;
    private int quantityOnHand;

    public Part(String partNumber, String name, String category, BigDecimal unitCost, BigDecimal sellingPrice,
                int quantityOnHand, int reorderLevel, int reorderQuantity, boolean universal, String preferredSupplier) {
        this.partNumber = partNumber;
        this.name = name;
        this.category = category;
        this.unitCost = unitCost;
        this.sellingPrice = sellingPrice;
        this.quantityOnHand = quantityOnHand;
        this.reorderLevel = reorderLevel;
        this.reorderQuantity = reorderQuantity;
        this.universal = universal;
        this.preferredSupplier = preferredSupplier;
    }

    public synchronized void deductStock(int quantity) {
        if (quantity <= 0) {
            throw new InventoryException("Quantity must be at least 1");
        }
        if (quantity > quantityOnHand) {
            throw new InventoryException("Not enough stock for " + partNumber + ": " + quantityOnHand
                    + " on hand, " + quantity + " requested");
        }
        quantityOnHand -= quantity;
    }

    public synchronized void addStock(int quantity) {
        if (quantity <= 0) {
            throw new InventoryException("Quantity must be at least 1");
        }
        quantityOnHand += quantity;
    }

    public boolean fits(String make, String model, int year) {
        return universal || compatibilities.stream().anyMatch(c -> c.matches(make, model, year));
    }

    public boolean isLowStock() {
        return quantityOnHand <= reorderLevel;
    }

    /** Called by the implementation through {@link InventoryService#addCompatibility}, which checks overlaps first. */
    public void addCompatibility(Compatibility compatibility) {
        compatibilities.add(compatibility);
    }

    public String getPartNumber() { return partNumber; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
    public BigDecimal getSellingPrice() { return sellingPrice; }
    public synchronized int getQuantityOnHand() { return quantityOnHand; }
    public int getReorderLevel() { return reorderLevel; }
    public int getReorderQuantity() { return reorderQuantity; }
    public boolean isUniversal() { return universal; }
    public String getPreferredSupplier() { return preferredSupplier; }
    public List<Compatibility> getCompatibilities() { return Collections.unmodifiableList(compatibilities); }
}
