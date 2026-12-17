package com.autocare.osgi.inventory.internal;

import com.autocare.osgi.inventory.api.Compatibility;
import com.autocare.osgi.inventory.api.InventoryException;
import com.autocare.osgi.inventory.api.InventoryService;
import com.autocare.osgi.inventory.api.LowStockAlert;
import com.autocare.osgi.inventory.api.Part;
import com.autocare.osgi.inventory.api.PartUsage;
import com.autocare.osgi.inventory.api.PurchaseOrder;
import com.autocare.osgi.inventory.api.PurchaseOrderLine;
import com.autocare.osgi.inventory.api.PurchaseOrderStatus;
import com.autocare.osgi.inventory.api.StockMovement;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In-memory implementation of {@link InventoryService}, registered in the OSGi service registry by
 * Declarative Services. It lives in the private {@code internal} package, so no other bundle depends on it.
 */
@Component(service = InventoryService.class)
public class InventoryServiceImpl implements InventoryService {

    private final Map<String, Part> parts = new ConcurrentHashMap<>();
    private final Map<String, PurchaseOrder> purchaseOrders = new ConcurrentHashMap<>();
    private final List<PartUsage> usages = new CopyOnWriteArrayList<>();
    private final List<StockMovement> ledger = new CopyOnWriteArrayList<>();
    private final AtomicInteger poSequence = new AtomicInteger();

    /** Loads demo data when the bundle starts, so the Gogo commands have something to show. */
    @Activate
    void activate() {
        DemoData.load(this);
    }

    // ----- Use case 1 -----

    @Override
    public Part addPart(String partNumber, String name, String category, BigDecimal unitCost, BigDecimal sellingPrice,
                        int openingStock, int reorderLevel, int reorderQuantity, boolean universal,
                        String preferredSupplier) {
        String key = partNumber.trim().toUpperCase();
        if (parts.containsKey(key)) {
            throw new InventoryException("Part number " + key + " already exists");
        }
        if (sellingPrice.compareTo(unitCost) < 0) {
            throw new InventoryException("Selling price cannot be lower than the unit cost");
        }
        if (openingStock < 0 || reorderLevel < 0 || reorderQuantity < 1) {
            throw new InventoryException("Stock and reorder values must not be negative; reorder quantity at least 1");
        }
        Part part = new Part(key, name, category, unitCost, sellingPrice, openingStock, reorderLevel,
                reorderQuantity, universal, preferredSupplier);
        if (parts.putIfAbsent(key, part) != null) {
            throw new InventoryException("Part number " + key + " already exists");
        }
        if (openingStock > 0) {
            record(part, "OPENING", openingStock, "Opening stock");
        }
        return part;
    }

    @Override
    public void addCompatibility(String partNumber, String make, String model, int yearFrom, int yearTo) {
        Part part = requirePart(partNumber);
        if (yearFrom > yearTo) {
            throw new InventoryException("'Year from' must not be after 'year to'");
        }
        Compatibility c = new Compatibility(make.trim(), model.trim(), yearFrom, yearTo);
        if (part.getCompatibilities().stream().anyMatch(c::overlaps)) {
            throw new InventoryException(part.getPartNumber() + " already fits " + make + " " + model
                    + " for some of those years");
        }
        part.addCompatibility(c);
    }

    @Override
    public List<Part> listParts() {
        return parts.values().stream().sorted(Comparator.comparing(Part::getPartNumber)).toList();
    }

    @Override
    public Optional<Part> findPart(String partNumber) {
        return Optional.ofNullable(parts.get(partNumber.trim().toUpperCase()));
    }

    @Override
    public List<Part> findCompatibleParts(String make, String model, int year) {
        return listParts().stream().filter(p -> p.fits(make, model, year)).toList();
    }

    // ----- Use case 2 -----

    @Override
    public PartUsage usePart(String workOrderRef, String vehicleMake, String vehicleModel, int vehicleYear,
                             String partNumber, int quantity) {
        Part part = requirePart(partNumber);
        if (!part.fits(vehicleMake, vehicleModel, vehicleYear)) {
            throw new InventoryException(part.getPartNumber() + " does not fit " + vehicleMake + " " + vehicleModel
                    + " " + vehicleYear);
        }
        part.deductStock(quantity);
        record(part, "WORK_ORDER_USAGE", -quantity, workOrderRef);
        PartUsage usage = new PartUsage(workOrderRef, part.getPartNumber(), quantity, part.getSellingPrice(),
                Instant.now());
        usages.add(usage);
        return usage;
    }

    @Override
    public List<PartUsage> partsUsedOn(String workOrderRef) {
        return usages.stream().filter(u -> u.workOrderRef().equalsIgnoreCase(workOrderRef)).toList();
    }

    @Override
    public BigDecimal partsTotal(String workOrderRef) {
        return partsUsedOn(workOrderRef).stream().map(PartUsage::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ----- Use case 3 -----

    @Override
    public List<LowStockAlert> lowStockAlerts() {
        return listParts().stream()
                .filter(Part::isLowStock)
                .map(p -> {
                    int onOrder = onOrder(p.getPartNumber());
                    return new LowStockAlert(p.getPartNumber(), p.getName(), p.getQuantityOnHand(),
                            p.getReorderLevel(), onOrder, suggestedQuantity(p, onOrder), p.getPreferredSupplier());
                })
                .toList();
    }

    /** Same rule as the Spring Boot version: reorder quantity, or enough to clear the level, minus what is on order. */
    static int suggestedQuantity(Part part, int onOrder) {
        if (part.getQuantityOnHand() + onOrder > part.getReorderLevel()) {
            return 0;
        }
        int needed = Math.max(part.getReorderQuantity(), part.getReorderLevel() + 1 - part.getQuantityOnHand());
        return Math.max(0, needed - onOrder);
    }

    private int onOrder(String partNumber) {
        return purchaseOrders.values().stream()
                .filter(po -> po.getStatus().isOpen())
                .flatMap(po -> po.getLines().stream())
                .filter(l -> l.getPart().getPartNumber().equals(partNumber))
                .mapToInt(PurchaseOrderLine::outstanding)
                .sum();
    }

    // ----- Use case 4 -----

    @Override
    public PurchaseOrder createPurchaseOrder(String supplier) {
        String number = String.format("PO-%d-%04d", LocalDate.now().getYear(), poSequence.incrementAndGet());
        PurchaseOrder po = new PurchaseOrder(number, supplier);
        purchaseOrders.put(number, po);
        return po;
    }

    @Override
    public PurchaseOrder addPurchaseOrderLine(String poNumber, String partNumber, int quantity) {
        PurchaseOrder po = requirePo(poNumber);
        po.addLine(requirePart(partNumber), quantity);
        return po;
    }

    @Override
    public PurchaseOrder submitPurchaseOrder(String poNumber) {
        PurchaseOrder po = requirePo(poNumber);
        po.submit(LocalDate.now());
        return po;
    }

    @Override
    public PurchaseOrder cancelPurchaseOrder(String poNumber) {
        PurchaseOrder po = requirePo(poNumber);
        po.cancel();
        return po;
    }

    @Override
    public List<PurchaseOrder> draftPurchaseOrdersFromLowStock() {
        Map<String, PurchaseOrder> drafts = new LinkedHashMap<>();
        for (LowStockAlert alert : lowStockAlerts()) {
            if (alert.alreadyCovered() || alert.preferredSupplier() == null) {
                continue;
            }
            PurchaseOrder po = drafts.computeIfAbsent(alert.preferredSupplier(), supplier ->
                    purchaseOrders.values().stream()
                            .filter(p -> p.getSupplier().equals(supplier) && p.getStatus() == PurchaseOrderStatus.DRAFT)
                            .min(Comparator.comparing(PurchaseOrder::getPoNumber))
                            .orElseGet(() -> createPurchaseOrder(supplier)));
            if (po.findLine(alert.partNumber()).isEmpty()) {
                po.addLine(requirePart(alert.partNumber()), alert.suggestedQuantity());
            }
        }
        return new ArrayList<>(drafts.values());
    }

    @Override
    public List<PurchaseOrder> listPurchaseOrders() {
        return purchaseOrders.values().stream().sorted(Comparator.comparing(PurchaseOrder::getPoNumber)).toList();
    }

    // ----- Use case 5 -----

    @Override
    public PurchaseOrder receiveGoods(String poNumber, Map<String, Integer> quantitiesByPartNumber) {
        PurchaseOrder po = requirePo(poNumber);
        if (quantitiesByPartNumber.values().stream().noneMatch(q -> q != null && q > 0)) {
            throw new InventoryException("Enter a received quantity for at least one part");
        }
        synchronized (po) {
            // Check the whole delivery before changing anything, so a bad entry leaves stock untouched.
            Map<PurchaseOrderLine, Integer> perLine = new LinkedHashMap<>();
            quantitiesByPartNumber.forEach((partNumber, qty) -> {
                if (qty == null || qty == 0) {
                    return;
                }
                PurchaseOrderLine line = po.findLine(partNumber)
                        .orElseThrow(() -> new InventoryException(partNumber + " is not on " + po.getPoNumber()));
                perLine.merge(line, qty, Integer::sum);
            });
            if (!po.getStatus().isOpen()) {
                throw new InventoryException("Cannot receive goods for " + po.getPoNumber() + " in status " + po.getStatus());
            }
            perLine.forEach((line, qty) -> {
                if (qty <= 0 || qty > line.outstanding()) {
                    throw new InventoryException("Cannot receive " + qty + " of " + line.getPart().getPartNumber()
                            + ": " + line.outstanding() + " still outstanding on " + po.getPoNumber());
                }
            });
            perLine.forEach((line, qty) -> {
                po.receive(line.getPart().getPartNumber(), qty);
                Part part = line.getPart();
                part.addStock(qty);
                part.setUnitCost(line.getUnitCost());
                record(part, "GOODS_RECEIVED", qty, po.getPoNumber());
            });
        }
        return po;
    }

    @Override
    public List<StockMovement> movements(String partNumber) {
        String key = partNumber.trim().toUpperCase();
        return ledger.stream().filter(m -> m.partNumber().equals(key)).toList();
    }

    // ----- helpers -----

    private void record(Part part, String type, int change, String reference) {
        ledger.add(new StockMovement(part.getPartNumber(), type, change, part.getQuantityOnHand(), reference,
                Instant.now()));
    }

    private Part requirePart(String partNumber) {
        return findPart(partNumber).orElseThrow(() -> new InventoryException("No part " + partNumber));
    }

    private PurchaseOrder requirePo(String poNumber) {
        PurchaseOrder po = purchaseOrders.get(poNumber.trim().toUpperCase());
        if (po == null) {
            throw new InventoryException("No purchase order " + poNumber);
        }
        return po;
    }
}
