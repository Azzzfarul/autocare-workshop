package com.autocare.osgi.inventory.api;

/**
 * A part at or below its reorder level.
 *
 * @param onOrder           units still to arrive on open purchase orders
 * @param suggestedQuantity how many more to order now (0 if open orders already cover it)
 */
public record LowStockAlert(String partNumber, String name, int quantityOnHand, int reorderLevel, int onOrder,
                            int suggestedQuantity, String preferredSupplier) {

    public boolean alreadyCovered() {
        return suggestedQuantity == 0;
    }
}
