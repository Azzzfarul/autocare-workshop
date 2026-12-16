package com.autocare.osgi.inventory.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** An order for parts sent to one supplier. The status rules are kept here, as in the Spring Boot version. */
public class PurchaseOrder {

    private final String poNumber;
    private final String supplier;
    private final List<PurchaseOrderLine> lines = new ArrayList<>();
    private PurchaseOrderStatus status = PurchaseOrderStatus.DRAFT;
    private LocalDate orderedOn;

    public PurchaseOrder(String poNumber, String supplier) {
        this.poNumber = poNumber;
        this.supplier = supplier;
    }

    public synchronized void addLine(Part part, int quantity) {
        requireStatus(PurchaseOrderStatus.DRAFT, "change lines on");
        if (quantity <= 0) {
            throw new InventoryException("Order quantity must be at least 1");
        }
        Optional<PurchaseOrderLine> existing = findLine(part.getPartNumber());
        if (existing.isPresent()) {
            existing.get().topUp(quantity);
        } else {
            lines.add(new PurchaseOrderLine(part, quantity, part.getUnitCost()));
        }
    }

    public synchronized void submit(LocalDate today) {
        requireStatus(PurchaseOrderStatus.DRAFT, "submit");
        if (lines.isEmpty()) {
            throw new InventoryException("Add at least one part before submitting " + poNumber);
        }
        status = PurchaseOrderStatus.ORDERED;
        orderedOn = today;
    }

    public synchronized void cancel() {
        boolean nothingReceived = lines.stream().allMatch(l -> l.getQuantityReceived() == 0);
        if (!(status == PurchaseOrderStatus.DRAFT || (status == PurchaseOrderStatus.ORDERED && nothingReceived))) {
            throw new InventoryException("Cannot cancel " + poNumber + " in status " + status);
        }
        status = PurchaseOrderStatus.CANCELLED;
    }

    /** Receives goods for one part. Partial deliveries allowed; more than outstanding is refused. */
    public synchronized PurchaseOrderLine receive(String partNumber, int quantity) {
        if (!status.isOpen()) {
            throw new InventoryException("Cannot receive goods for " + poNumber + " in status " + status);
        }
        PurchaseOrderLine line = findLine(partNumber)
                .orElseThrow(() -> new InventoryException(partNumber + " is not on " + poNumber));
        if (quantity <= 0 || quantity > line.outstanding()) {
            throw new InventoryException("Cannot receive " + quantity + " of " + partNumber + ": "
                    + line.outstanding() + " still outstanding on " + poNumber);
        }
        line.receive(quantity);
        status = lines.stream().allMatch(l -> l.outstanding() == 0)
                ? PurchaseOrderStatus.RECEIVED : PurchaseOrderStatus.PARTIALLY_RECEIVED;
        return line;
    }

    public Optional<PurchaseOrderLine> findLine(String partNumber) {
        return lines.stream().filter(l -> l.getPart().getPartNumber().equalsIgnoreCase(partNumber)).findFirst();
    }

    public BigDecimal total() {
        return lines.stream().map(l -> l.getUnitCost().multiply(BigDecimal.valueOf(l.getQuantityOrdered())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void requireStatus(PurchaseOrderStatus required, String action) {
        if (status != required) {
            throw new InventoryException("Cannot " + action + " " + poNumber + ": it is " + status);
        }
    }

    public String getPoNumber() { return poNumber; }
    public String getSupplier() { return supplier; }
    public synchronized PurchaseOrderStatus getStatus() { return status; }
    public LocalDate getOrderedOn() { return orderedOn; }
    public List<PurchaseOrderLine> getLines() { return Collections.unmodifiableList(lines); }
}
