package rs.milutinovic.carservice.inventory;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import rs.milutinovic.carservice.inventory.dto.NewPartForm;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** REST API for Module 4, so other modules and the Swagger page can use inventory without the web pages. */
@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@Tag(name = "Inventory", description = "Module 4: parts catalogue, stock, low-stock alerts, purchase orders")
public class InventoryController {

    private final PartCatalogService catalogService;
    private final StockService stockService;
    private final PurchaseOrderService purchaseOrderService;

    public record PartView(Long id, String partNumber, String name, PartCategory category, BigDecimal sellingPrice,
                           int quantityOnHand, int reorderLevel, boolean lowStock, List<String> fits) {
        static PartView from(Part p) {
            return new PartView(p.getId(), p.getPartNumber(), p.getName(), p.getCategory(), p.getSellingPrice(),
                    p.getQuantityOnHand(), p.getReorderLevel(), p.isLowStock(),
                    p.isUniversal() ? List.of("All vehicles")
                            : p.getCompatibilities().stream().map(PartCompatibility::label).toList());
        }
    }

    public record AlertView(String partNumber, String name, int quantityOnHand, int reorderLevel, int onOrder,
                            int suggestedQuantity, String severity) {
    }

    public record UsageView(Long id, String partNumber, String name, int quantity, BigDecimal unitPrice,
                            BigDecimal lineTotal, Instant usedAt) {
        static UsageView from(WorkOrderPart u) {
            return new UsageView(u.getId(), u.getPart().getPartNumber(), u.getPart().getName(), u.getQuantity(),
                    u.getUnitPrice(), u.lineTotal(), u.getUsedAt());
        }
    }

    public record UsePartRequest(Long partId, int quantity) {
    }

    public record PoLineView(Long lineId, String partNumber, int ordered, int received, BigDecimal unitCost) {
    }

    public record PoView(Long id, String poNumber, String supplier, PurchaseOrderStatus status, LocalDate expectedDate,
                         BigDecimal total, List<PoLineView> lines) {
        static PoView from(PurchaseOrder po) {
            return new PoView(po.getId(), po.getPoNumber(), po.getSupplier().getName(), po.getStatus(),
                    po.getExpectedDate(), po.total(), po.getLines().stream()
                    .map(l -> new PoLineView(l.getId(), l.getPart().getPartNumber(), l.getQuantityOrdered(),
                            l.getQuantityReceived(), l.getUnitCost()))
                    .toList());
        }
    }

    @GetMapping("/parts")
    public List<PartView> parts() {
        return catalogService.listParts().stream().map(PartView::from).toList();
    }

    @PostMapping("/parts")
    @ResponseStatus(HttpStatus.CREATED)
    public PartView createPart(@Valid @RequestBody NewPartForm form) {
        return PartView.from(catalogService.createPart(form));
    }

    @GetMapping("/parts/compatible")
    @Operation(summary = "Parts that fit a vehicle", description = "Universal parts are always included.")
    public List<PartView> compatible(@RequestParam Long vehicleId, @RequestParam(required = false) PartCategory category) {
        return catalogService.findCompatibleParts(vehicleId, category).stream().map(PartView::from).toList();
    }

    @GetMapping("/low-stock")
    public List<AlertView> lowStock() {
        return stockService.lowStockAlerts().stream()
                .map(a -> new AlertView(a.part().getPartNumber(), a.part().getName(), a.part().getQuantityOnHand(),
                        a.part().getReorderLevel(), a.onOrder(), a.suggestedQuantity(), a.severity()))
                .toList();
    }

    @GetMapping("/work-orders/{workOrderId}/parts")
    public List<UsageView> partsOnWorkOrder(@PathVariable Long workOrderId) {
        return stockService.partsUsedOn(workOrderId).stream().map(UsageView::from).toList();
    }

    @PostMapping("/work-orders/{workOrderId}/parts")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Use a part on a work order", description = "Deducts stock. 422 if not enough stock, "
            + "the part does not fit the vehicle, or the work order is closed.")
    public UsageView usePart(@PathVariable Long workOrderId, @RequestBody UsePartRequest request) {
        return UsageView.from(stockService.usePartOnWorkOrder(workOrderId, request.partId(), request.quantity()));
    }

    @GetMapping("/purchase-orders")
    public List<PoView> purchaseOrders() {
        return purchaseOrderService.listPurchaseOrders().stream().map(PoView::from).toList();
    }

    @PostMapping("/purchase-orders/generate")
    @Operation(summary = "Draft purchase orders from low-stock alerts", description = "One draft per preferred supplier.")
    public List<PoView> generate() {
        return purchaseOrderService.generateDraftsFromLowStock().stream().map(PoView::from).toList();
    }

    @PostMapping("/purchase-orders/{id}/submit")
    public PoView submit(@PathVariable Long id) {
        return PoView.from(purchaseOrderService.submit(id));
    }

    @PostMapping("/purchase-orders/{id}/receive")
    @Operation(summary = "Record goods received", description = "Body maps PO line id to quantity received. "
            + "Partial deliveries are allowed; receiving more than is outstanding is refused.")
    public PoView receive(@PathVariable Long id, @RequestBody Map<Long, Integer> quantities,
                          @RequestParam(required = false) String deliveryNote) {
        return PoView.from(purchaseOrderService.receiveGoods(id, quantities, deliveryNote));
    }
}
