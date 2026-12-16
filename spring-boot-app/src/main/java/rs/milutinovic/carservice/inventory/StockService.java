package rs.milutinovic.carservice.inventory;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.common.exception.ResourceNotFoundException;
import rs.milutinovic.carservice.vehicle.Vehicle;
import rs.milutinovic.carservice.workorder.WorkOrder;
import rs.milutinovic.carservice.workorder.WorkOrderService;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;

/**
 * USE CASE 2: Auto-deduct stock when parts are used on a work order (and return unused parts).
 * USE CASE 3: Low-stock alerts.
 *
 * <p>Uses Module 3 only through {@link WorkOrderService#getById}: the required interface of this component.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockService implements WorkOrderPartsProvider {

    private final PartRepository partRepository;
    private final StockMovementRepository movementRepository;
    private final WorkOrderPartRepository workOrderPartRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final WorkOrderService workOrderService;

    /**
     * Records a part used on a work order and takes it out of stock in the same transaction.
     * Rules: the work order must still be open, the part must fit the work order's vehicle,
     * and there must be enough stock.
     */
    @Transactional
    public WorkOrderPart usePartOnWorkOrder(Long workOrderId, Long partId, int quantity) {
        if (quantity <= 0) {
            throw new InvalidStateException("Quantity must be at least 1");
        }
        WorkOrder workOrder = workOrderService.getById(workOrderId);
        if (workOrder.getStatus().isTerminal()) {
            throw new InvalidStateException("Work order " + workOrderId + " is " + workOrder.getStatus()
                    + "; parts can only be added to open work orders");
        }
        Part part = partRepository.findById(partId).orElseThrow(() -> new ResourceNotFoundException("Part", partId));
        Vehicle vehicle = workOrder.getVehicle();
        if (!part.fits(vehicle.getMake(), vehicle.getModel(), vehicle.getYear())) {
            throw new InvalidStateException(part.getPartNumber() + " (" + part.getName() + ") does not fit "
                    + vehicle.getMake() + " " + vehicle.getModel() + " " + vehicle.getYear());
        }

        part.deductStock(quantity);
        recordMovement(part, StockMovementType.WORK_ORDER_USAGE, -quantity, "WO-" + workOrderId);

        return workOrderPartRepository.save(WorkOrderPart.builder()
                .workOrder(workOrder)
                .part(part)
                .quantity(quantity)
                .unitPrice(part.getSellingPrice())
                .build());
    }

    /** Puts unused units back into stock. The work order must still be open. */
    @Transactional
    public void returnPartFromWorkOrder(Long workOrderPartId, int quantity) {
        WorkOrderPart usage = workOrderPartRepository.findById(workOrderPartId)
                .orElseThrow(() -> new ResourceNotFoundException("WorkOrderPart", workOrderPartId));
        if (usage.getWorkOrder().getStatus().isTerminal()) {
            throw new InvalidStateException("Work order " + usage.getWorkOrder().getId() + " is closed; "
                    + "parts on it can no longer be returned");
        }
        if (quantity <= 0 || quantity > usage.getQuantity()) {
            throw new InvalidStateException("You can return between 1 and " + usage.getQuantity() + " units");
        }
        Part part = usage.getPart();
        part.addStock(quantity);
        recordMovement(part, StockMovementType.WORK_ORDER_RETURN, quantity, "WO-" + usage.getWorkOrder().getId());
        if (quantity == usage.getQuantity()) {
            workOrderPartRepository.delete(usage);
        } else {
            usage.setQuantity(usage.getQuantity() - quantity);
        }
    }

    @Override
    public List<WorkOrderPart> partsUsedOn(Long workOrderId) {
        return workOrderPartRepository.findByWorkOrderIdOrderByIdAsc(workOrderId);
    }

    @Override
    public BigDecimal partsTotal(Long workOrderId) {
        return partsUsedOn(workOrderId).stream()
                .map(WorkOrderPart::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Parts at or below their reorder level. For each one, works out what is already on open purchase orders
     * and how many more to order, so the store keeper does not order the same parts twice.
     */
    public List<LowStockAlert> lowStockAlerts() {
        return partRepository.findLowStock().stream()
                .map(this::toAlert)
                .toList();
    }

    LowStockAlert toAlert(Part part) {
        int onOrder = purchaseOrderRepository.sumOutstanding(part.getId(),
                EnumSet.of(PurchaseOrderStatus.ORDERED, PurchaseOrderStatus.PARTIALLY_RECEIVED));
        return new LowStockAlert(part, onOrder, suggestedOrderQuantity(part, onOrder));
    }

    /**
     * Order the part's reorder quantity, but at least enough to get back above the reorder level,
     * minus what is already on its way. Never negative.
     */
    static int suggestedOrderQuantity(Part part, int onOrder) {
        int needed = Math.max(part.getReorderQuantity(), part.getReorderLevel() + 1 - part.getQuantityOnHand());
        int expected = part.getQuantityOnHand() + onOrder;
        if (expected > part.getReorderLevel()) {
            return 0;
        }
        return Math.max(0, needed - onOrder);
    }

    public List<StockMovement> movementsFor(Long partId) {
        return movementRepository.findByPartIdOrderByIdDesc(partId);
    }

    public List<StockMovement> recentMovements() {
        return movementRepository.findTop15ByOrderByIdDesc();
    }

    void recordMovement(Part part, StockMovementType type, int change, String reference) {
        movementRepository.save(StockMovement.builder()
                .part(part)
                .type(type)
                .quantityChange(change)
                .balanceAfter(part.getQuantityOnHand())
                .reference(reference)
                .build());
    }
}
