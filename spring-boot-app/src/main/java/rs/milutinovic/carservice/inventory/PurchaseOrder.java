package rs.milutinovic.carservice.inventory;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import rs.milutinovic.carservice.common.exception.InvalidStateException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * An order for parts sent to one supplier. Module 4 (new).
 *
 * <p>The status rules are kept on the entity (like WorkOrder.transitionTo in the base app),
 * so the service layer cannot put a purchase order into an impossible state.
 */
@Entity
@Table(name = "purchase_order")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "po_number", nullable = false, unique = true, length = 20)
    private String poNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PurchaseOrderStatus status = PurchaseOrderStatus.DRAFT;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "ordered_at")
    private Instant orderedAt;

    @Column(name = "expected_date")
    private LocalDate expectedDate;

    @Column(name = "received_at")
    private Instant receivedAt;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @Builder.Default
    private List<PurchaseOrderLine> lines = new ArrayList<>();

    /** Adds a part, or tops up the quantity if the part is already on this order. Only while DRAFT. */
    public PurchaseOrderLine addLine(Part part, int quantity, BigDecimal unitCost) {
        if (status != PurchaseOrderStatus.DRAFT) {
            throw new InvalidStateException("Lines can only be changed while " + poNumber + " is a draft");
        }
        if (quantity <= 0) {
            throw new InvalidStateException("Order quantity must be at least 1");
        }
        for (PurchaseOrderLine line : lines) {
            if (line.getPart().getId() != null && line.getPart().getId().equals(part.getId())) {
                line.setQuantityOrdered(line.getQuantityOrdered() + quantity);
                if (unitCost != null) {
                    line.setUnitCost(unitCost); // a draft always carries the latest agreed cost
                }
                return line;
            }
        }
        PurchaseOrderLine line = PurchaseOrderLine.builder()
                .purchaseOrder(this)
                .part(part)
                .quantityOrdered(quantity)
                .unitCost(unitCost)
                .build();
        lines.add(line);
        return line;
    }

    public void removeLine(PurchaseOrderLine line) {
        if (status != PurchaseOrderStatus.DRAFT) {
            throw new InvalidStateException("Lines can only be changed while " + poNumber + " is a draft");
        }
        lines.remove(line);
    }

    /** DRAFT -> ORDERED: the order is sent to the supplier. */
    public void submit(LocalDate today) {
        if (status != PurchaseOrderStatus.DRAFT) {
            throw new InvalidStateException("Only a draft can be submitted; " + poNumber + " is " + status);
        }
        if (lines.isEmpty()) {
            throw new InvalidStateException("Add at least one part before submitting " + poNumber);
        }
        status = PurchaseOrderStatus.ORDERED;
        orderedAt = Instant.now();
        expectedDate = today.plusDays(supplier.getLeadTimeDays());
    }

    public void cancel() {
        boolean nothingReceived = lines.stream().allMatch(l -> l.getQuantityReceived() == 0);
        if (!(status == PurchaseOrderStatus.DRAFT || (status == PurchaseOrderStatus.ORDERED && nothingReceived))) {
            throw new InvalidStateException("Cannot cancel " + poNumber + " in status " + status
                    + " (only drafts, or ordered POs with nothing received yet)");
        }
        status = PurchaseOrderStatus.CANCELLED;
    }

    /**
     * Records goods arriving for one line. Partial deliveries are allowed, over-delivery is not.
     * Updates the PO status to PARTIALLY_RECEIVED or RECEIVED.
     */
    public void receive(PurchaseOrderLine line, int quantity) {
        if (!status.isOpen()) {
            throw new InvalidStateException("Cannot receive goods for " + poNumber + " in status " + status);
        }
        if (!lines.contains(line)) {
            throw new InvalidStateException("That line does not belong to " + poNumber);
        }
        if (quantity <= 0) {
            throw new InvalidStateException("Received quantity must be at least 1");
        }
        if (quantity > line.outstanding()) {
            throw new InvalidStateException("Cannot receive " + quantity + " of " + line.getPart().getPartNumber()
                    + ": only " + line.outstanding() + " still outstanding on " + poNumber);
        }
        line.setQuantityReceived(line.getQuantityReceived() + quantity);
        refreshReceiptStatus();
    }

    private void refreshReceiptStatus() {
        boolean allReceived = lines.stream().allMatch(l -> l.outstanding() == 0);
        if (allReceived) {
            status = PurchaseOrderStatus.RECEIVED;
            receivedAt = Instant.now();
        } else {
            status = PurchaseOrderStatus.PARTIALLY_RECEIVED;
        }
    }

    public BigDecimal total() {
        return lines.stream().map(PurchaseOrderLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean isOverdue(LocalDate today) {
        return status.isOpen() && expectedDate != null && today.isAfter(expectedDate);
    }
}
