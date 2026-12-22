package com.autocare.osgi.inventory.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Provided interface of the inventory bundle. Other bundles (for example billing) get it from the
 * OSGi service registry with {@code @Reference InventoryService inventory;}.
 *
 * <p>Every method that breaks a business rule throws {@link InventoryException} with a readable message.
 */
public interface InventoryService {

    // ----- Use case 1: parts catalogue with car-model compatibility -----

    Part addPart(String partNumber, String name, String category, BigDecimal unitCost, BigDecimal sellingPrice,
                 int openingStock, int reorderLevel, int reorderQuantity, boolean universal, String preferredSupplier);

    void addCompatibility(String partNumber, String make, String model, int yearFrom, int yearTo);

    List<Part> listParts();

    Optional<Part> findPart(String partNumber);

    /** Parts that fit this make, model and year (universal parts included). */
    List<Part> findCompatibleParts(String make, String model, int year);

    // ----- Use case 2: auto-deduct stock when parts are used on a work order -----

    /**
     * Records a part used on a work order and deducts stock. The vehicle details are checked against the
     * part's compatibility list; stock may not go below zero.
     */
    PartUsage usePart(String workOrderRef, String vehicleMake, String vehicleModel, int vehicleYear,
                      String partNumber, int quantity);

    List<PartUsage> partsUsedOn(String workOrderRef);

    BigDecimal partsTotal(String workOrderRef);

    // ----- Use case 3: low-stock alerts -----

    List<LowStockAlert> lowStockAlerts();

    // ----- Use case 4: purchase orders to suppliers -----

    PurchaseOrder createPurchaseOrder(String supplier);

    PurchaseOrder addPurchaseOrderLine(String poNumber, String partNumber, int quantity);

    PurchaseOrder submitPurchaseOrder(String poNumber);

    PurchaseOrder cancelPurchaseOrder(String poNumber);

    /** One draft per preferred supplier for every low-stock part not already on an open order. */
    List<PurchaseOrder> draftPurchaseOrdersFromLowStock();

    List<PurchaseOrder> listPurchaseOrders();

    // ----- Use case 5: record goods received -----

    /** Receives goods for a PO: part number to quantity. Partial deliveries allowed, over-delivery refused. */
    PurchaseOrder receiveGoods(String poNumber, Map<String, Integer> quantitiesByPartNumber);

    List<StockMovement> movements(String partNumber);
}
