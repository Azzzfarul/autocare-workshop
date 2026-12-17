package rs.milutinovic.carservice.inventory.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.inventory.*;
import rs.milutinovic.carservice.inventory.dto.NewPartForm;
import rs.milutinovic.carservice.vehicle.Vehicle;
import rs.milutinovic.carservice.vehicle.VehicleRepository;
import rs.milutinovic.carservice.workorder.WorkOrder;
import rs.milutinovic.carservice.workorder.WorkOrderService;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Web pages for Module 4: Parts Inventory &amp; Procurement.
 *
 * <ul>
 *   <li>{@code /inventory}: stock overview, low-stock alerts (UC3), find parts for a vehicle (UC1)</li>
 *   <li>{@code /inventory/parts/{id}}: part detail, compatibility (UC1), stock ledger</li>
 *   <li>{@code /inventory/work-orders}: use parts on a work order, auto-deducting stock (UC2)</li>
 *   <li>{@code /inventory/purchase-orders}: purchase orders (UC4) and goods received (UC5)</li>
 * </ul>
 */
@Controller
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryPageController {

    private final PartCatalogService catalogService;
    private final StockService stockService;
    private final PurchaseOrderService purchaseOrderService;
    private final VehicleRepository vehicleRepository;
    private final WorkOrderService workOrderService;

    // ---------- Overview, low-stock alerts, compatible-part search ----------

    @GetMapping
    public String index(@RequestParam(required = false) Long vehicleId,
                        @RequestParam(required = false) PartCategory category,
                        Model model) {
        List<Part> parts = catalogService.listParts();
        List<LowStockAlert> alerts = stockService.lowStockAlerts();
        model.addAttribute("parts", parts);
        model.addAttribute("alerts", alerts);
        model.addAttribute("categories", PartCategory.values());
        model.addAttribute("vehicles", vehicleRepository.findAll());
        model.addAttribute("recentMovements", stockService.recentMovements());
        model.addAttribute("stockValue", parts.stream()
                .map(p -> p.getUnitCost().multiply(java.math.BigDecimal.valueOf(p.getQuantityOnHand())))
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        model.addAttribute("openPoCount", purchaseOrderService.listPurchaseOrders().stream()
                .filter(po -> po.getStatus().isOpen()).count());

        if (vehicleId != null) {
            Vehicle vehicle = vehicleRepository.findById(vehicleId).orElse(null);
            if (vehicle != null) {
                model.addAttribute("selectedVehicle", vehicle);
                model.addAttribute("selectedCategory", category);
                model.addAttribute("compatibleParts", catalogService.findCompatibleParts(vehicleId, category));
            }
        }
        return "inventory/index";
    }

    // ---------- UC1: parts catalogue with compatibility ----------

    @GetMapping("/parts/new")
    public String newPart(Model model) {
        model.addAttribute("categories", PartCategory.values());
        model.addAttribute("suppliers", catalogService.listSuppliers());
        return "inventory/part-form";
    }

    @PostMapping("/parts")
    public String createPart(@Valid @ModelAttribute NewPartForm form, BindingResult binding, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            ra.addFlashAttribute("errorMessage", "Please fill in every field with a valid value ("
                    + binding.getFieldErrors().stream().map(e -> e.getField()).distinct().toList() + ")");
            return "redirect:/inventory/parts/new";
        }
        try {
            Part part = catalogService.createPart(form);
            ra.addFlashAttribute("successMessage", "Part " + part.getPartNumber() + " added. Now add the car models it fits.");
            return "redirect:/inventory/parts/" + part.getId();
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/inventory/parts/new";
        }
    }

    @GetMapping("/parts/{id}")
    public String partDetail(@PathVariable Long id, Model model) {
        Part part = catalogService.getPart(id);
        model.addAttribute("part", part);
        model.addAttribute("movements", stockService.movementsFor(id));
        return "inventory/part-detail";
    }

    @PostMapping("/parts/{id}/compatibility")
    public String addCompatibility(@PathVariable Long id, @RequestParam String make, @RequestParam String model,
                                   @RequestParam int yearFrom, @RequestParam int yearTo, RedirectAttributes ra) {
        try {
            catalogService.addCompatibility(id, make, model, yearFrom, yearTo);
            ra.addFlashAttribute("successMessage", "Compatibility added: " + make + " " + model
                    + " (" + yearFrom + "-" + yearTo + ")");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/inventory/parts/" + id;
    }

    @PostMapping("/parts/{id}/compatibility/{compatibilityId}/delete")
    public String removeCompatibility(@PathVariable Long id, @PathVariable Long compatibilityId, RedirectAttributes ra) {
        try {
            catalogService.removeCompatibility(id, compatibilityId);
            ra.addFlashAttribute("successMessage", "Compatibility removed");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/inventory/parts/" + id;
    }

    // ---------- UC2: use parts on a work order (auto-deduct stock) ----------

    @GetMapping("/work-orders")
    public String workOrders(@RequestParam(required = false) Long workOrderId, Model model) {
        List<WorkOrder> workOrders = workOrderService.list(null, Pageable.unpaged()).getContent();
        model.addAttribute("workOrders", workOrders);
        if (workOrderId == null && !workOrders.isEmpty()) {
            workOrderId = workOrders.stream().filter(w -> !w.getStatus().isTerminal())
                    .map(WorkOrder::getId).findFirst().orElse(workOrders.get(0).getId());
        }
        if (workOrderId != null) {
            WorkOrder wo = workOrderService.getById(workOrderId);
            Vehicle v = wo.getVehicle();
            model.addAttribute("workOrder", wo);
            model.addAttribute("usedParts", stockService.partsUsedOn(workOrderId));
            model.addAttribute("partsTotal", stockService.partsTotal(workOrderId));
            model.addAttribute("compatibleParts",
                    catalogService.findCompatibleParts(v.getMake(), v.getModel(), v.getYear(), null));
        }
        return "inventory/work-order-parts";
    }

    @PostMapping("/work-orders/{workOrderId}/parts")
    public String usePart(@PathVariable Long workOrderId, @RequestParam Long partId, @RequestParam int quantity,
                          RedirectAttributes ra) {
        try {
            WorkOrderPart used = stockService.usePartOnWorkOrder(workOrderId, partId, quantity);
            Part part = used.getPart();
            String msg = quantity + " x " + part.getPartNumber() + " added to WO-" + workOrderId
                    + ". Stock left: " + part.getQuantityOnHand() + ".";
            if (part.isLowStock()) {
                msg += " This part is now low on stock.";
            }
            ra.addFlashAttribute("successMessage", msg);
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/inventory/work-orders?workOrderId=" + workOrderId;
    }

    @PostMapping("/work-orders/{workOrderId}/parts/{usageId}/return")
    public String returnPart(@PathVariable Long workOrderId, @PathVariable Long usageId, @RequestParam int quantity,
                             RedirectAttributes ra) {
        try {
            stockService.returnPartFromWorkOrder(usageId, quantity);
            ra.addFlashAttribute("successMessage", quantity + " unit(s) returned to stock");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/inventory/work-orders?workOrderId=" + workOrderId;
    }

    // ---------- UC4: purchase orders ----------

    @GetMapping("/purchase-orders")
    public String purchaseOrders(Model model) {
        model.addAttribute("purchaseOrders", purchaseOrderService.listPurchaseOrders());
        model.addAttribute("suppliers", catalogService.listSuppliers());
        model.addAttribute("today", LocalDate.now());
        return "inventory/purchase-orders";
    }

    @PostMapping("/purchase-orders")
    public String createPurchaseOrder(@RequestParam Long supplierId, @RequestParam(required = false) String notes,
                                      RedirectAttributes ra) {
        PurchaseOrder po = purchaseOrderService.createDraft(supplierId, notes);
        ra.addFlashAttribute("successMessage", po.getPoNumber() + " created as a draft. Add the parts to order.");
        return "redirect:/inventory/purchase-orders/" + po.getId();
    }

    @PostMapping("/purchase-orders/generate")
    public String generateFromLowStock(RedirectAttributes ra) {
        List<PurchaseOrder> drafts = purchaseOrderService.generateDraftsFromLowStock();
        if (drafts.isEmpty()) {
            ra.addFlashAttribute("successMessage", "Nothing to order: every low-stock part is already on an open purchase order.");
        } else {
            ra.addFlashAttribute("successMessage", "Draft purchase orders ready: "
                    + String.join(", ", drafts.stream().map(PurchaseOrder::getPoNumber).toList())
                    + ". Check them and submit.");
        }
        return "redirect:/inventory/purchase-orders";
    }

    @GetMapping("/purchase-orders/{id}")
    public String purchaseOrderDetail(@PathVariable Long id, Model model) {
        PurchaseOrder po = purchaseOrderService.getPurchaseOrder(id);
        model.addAttribute("po", po);
        model.addAttribute("parts", catalogService.listParts());
        model.addAttribute("receipts", purchaseOrderService.receiptsFor(id));
        model.addAttribute("today", LocalDate.now());
        return "inventory/purchase-order-detail";
    }

    @PostMapping("/purchase-orders/{id}/lines")
    public String addLine(@PathVariable Long id, @RequestParam Long partId, @RequestParam int quantity,
                          RedirectAttributes ra) {
        try {
            purchaseOrderService.addLine(id, partId, quantity);
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/inventory/purchase-orders/" + id;
    }

    @PostMapping("/purchase-orders/{id}/lines/{lineId}/delete")
    public String removeLine(@PathVariable Long id, @PathVariable Long lineId, RedirectAttributes ra) {
        try {
            purchaseOrderService.removeLine(id, lineId);
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/inventory/purchase-orders/" + id;
    }

    @PostMapping("/purchase-orders/{id}/submit")
    public String submit(@PathVariable Long id, RedirectAttributes ra) {
        try {
            PurchaseOrder po = purchaseOrderService.submit(id);
            ra.addFlashAttribute("successMessage", po.getPoNumber() + " sent to " + po.getSupplier().getName()
                    + ". Expected delivery: " + po.getExpectedDate());
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/inventory/purchase-orders/" + id;
    }

    @PostMapping("/purchase-orders/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes ra) {
        try {
            PurchaseOrder po = purchaseOrderService.cancel(id);
            ra.addFlashAttribute("successMessage", po.getPoNumber() + " cancelled");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/inventory/purchase-orders/" + id;
    }

    // ---------- UC5: record goods received ----------

    @PostMapping("/purchase-orders/{id}/receive")
    public String receive(@PathVariable Long id, @RequestParam Map<String, String> params, RedirectAttributes ra) {
        try {
            Map<Long, Integer> quantities = new HashMap<>();
            for (Map.Entry<String, String> param : params.entrySet()) {
                String key = param.getKey();
                String value = param.getValue();
                if (key.startsWith("qty_") && value != null && !value.isBlank()) {
                    try {
                        quantities.put(Long.valueOf(key.substring(4)), Integer.valueOf(value.trim()));
                    } catch (NumberFormatException e) {
                        throw new InvalidStateException("Received quantities must be whole numbers (got \"" + value.trim() + "\")");
                    }
                }
            }
            PurchaseOrder po = purchaseOrderService.receiveGoods(id, quantities, params.get("deliveryNote"));
            ra.addFlashAttribute("successMessage", "Goods received for " + po.getPoNumber()
                    + ". Stock updated. Status: " + po.getStatus());
        } catch (RuntimeException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/inventory/purchase-orders/" + id;
    }
}
