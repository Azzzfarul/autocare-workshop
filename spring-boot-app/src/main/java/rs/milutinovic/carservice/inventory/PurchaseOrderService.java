package rs.milutinovic.carservice.inventory;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.common.exception.ResourceNotFoundException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * USE CASE 4: Purchase orders to suppliers.
 * USE CASE 5: Record goods received.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierRepository supplierRepository;
    private final PartRepository partRepository;
    private final GoodsReceiptRepository goodsReceiptRepository;
    private final StockService stockService;

    public List<PurchaseOrder> listPurchaseOrders() {
        return purchaseOrderRepository.findAllByOrderByIdDesc();
    }

    public PurchaseOrder getPurchaseOrder(Long id) {
        return purchaseOrderRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", id));
    }

    public List<GoodsReceipt> receiptsFor(Long purchaseOrderId) {
        return goodsReceiptRepository.findByLinePurchaseOrderIdOrderByIdAsc(purchaseOrderId);
    }

    @Transactional
    public PurchaseOrder createDraft(Long supplierId, String notes) {
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", supplierId));
        return purchaseOrderRepository.save(PurchaseOrder.builder()
                .poNumber(nextPoNumber())
                .supplier(supplier)
                .notes(notes)
                .build());
    }

    @Transactional
    public PurchaseOrder addLine(Long purchaseOrderId, Long partId, int quantity) {
        PurchaseOrder po = getPurchaseOrder(purchaseOrderId);
        Part part = partRepository.findById(partId).orElseThrow(() -> new ResourceNotFoundException("Part", partId));
        po.addLine(part, quantity, part.getUnitCost());
        return po;
    }

    @Transactional
    public PurchaseOrder removeLine(Long purchaseOrderId, Long lineId) {
        PurchaseOrder po = getPurchaseOrder(purchaseOrderId);
        PurchaseOrderLine line = findLine(po, lineId);
        po.removeLine(line);
        return po;
    }

    @Transactional
    public PurchaseOrder submit(Long purchaseOrderId) {
        PurchaseOrder po = getPurchaseOrder(purchaseOrderId);
        po.submit(LocalDate.now());
        return po;
    }

    @Transactional
    public PurchaseOrder cancel(Long purchaseOrderId) {
        PurchaseOrder po = getPurchaseOrder(purchaseOrderId);
        po.cancel();
        return po;
    }

    /**
     * Turns the current low-stock alerts into draft purchase orders, one per preferred supplier.
     * If that supplier already has a draft, the lines are added to it instead of making another one.
     * Parts already covered by open orders, or with no preferred supplier, are skipped.
     */
    @Transactional
    public List<PurchaseOrder> generateDraftsFromLowStock() {
        Map<Long, List<LowStockAlert>> bySupplier = new LinkedHashMap<>();
        for (LowStockAlert alert : stockService.lowStockAlerts()) {
            Supplier supplier = alert.part().getPreferredSupplier();
            if (alert.alreadyCovered() || supplier == null) {
                continue;
            }
            bySupplier.computeIfAbsent(supplier.getId(), k -> new ArrayList<>()).add(alert);
        }
        List<PurchaseOrder> result = new ArrayList<>();
        for (Map.Entry<Long, List<LowStockAlert>> entry : bySupplier.entrySet()) {
            PurchaseOrder po = purchaseOrderRepository
                    .findBySupplierIdAndStatus(entry.getKey(), PurchaseOrderStatus.DRAFT).stream()
                    .findFirst()
                    .orElseGet(() -> createDraft(entry.getKey(), "Generated from low-stock alerts"));
            for (LowStockAlert alert : entry.getValue()) {
                boolean alreadyOnDraft = po.getLines().stream()
                        .anyMatch(l -> l.getPart().getId().equals(alert.part().getId()));
                if (!alreadyOnDraft) {
                    po.addLine(alert.part(), alert.suggestedQuantity(), alert.part().getUnitCost());
                }
            }
            result.add(po);
        }
        return result;
    }

    /**
     * Records a delivery against an ordered PO. {@code quantities} maps PO line id to units received
     * (zero or missing means nothing arrived for that line). Each received line adds stock, updates the
     * part's unit cost to the PO price, writes a stock movement and a goods receipt record.
     */
    @Transactional
    public PurchaseOrder receiveGoods(Long purchaseOrderId, Map<Long, Integer> quantities, String deliveryNote) {
        PurchaseOrder po = getPurchaseOrder(purchaseOrderId);
        boolean anything = quantities.values().stream().anyMatch(q -> q != null && q > 0);
        if (!anything) {
            throw new InvalidStateException("Enter a received quantity for at least one line");
        }
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Integer qty = entry.getValue();
            if (qty == null || qty == 0) {
                continue;
            }
            PurchaseOrderLine line = findLine(po, entry.getKey());
            po.receive(line, qty);

            Part part = line.getPart();
            part.addStock(qty);
            part.setUnitCost(line.getUnitCost());
            stockService.recordMovement(part, StockMovementType.GOODS_RECEIVED, qty, po.getPoNumber());
            goodsReceiptRepository.save(GoodsReceipt.builder()
                    .line(line)
                    .quantityReceived(qty)
                    .deliveryNote(deliveryNote == null || deliveryNote.isBlank() ? null : deliveryNote.trim())
                    .build());
        }
        return po;
    }

    private PurchaseOrderLine findLine(PurchaseOrder po, Long lineId) {
        return po.getLines().stream()
                .filter(l -> l.getId().equals(lineId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrderLine", lineId));
    }

    private String nextPoNumber() {
        int year = LocalDate.now().getYear();
        long n = purchaseOrderRepository.count() + 1;
        return String.format("PO-%d-%04d", year, n);
    }
}
