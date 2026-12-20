package com.autocare.osgi.inventory.internal;

import com.autocare.osgi.inventory.api.InventoryException;
import com.autocare.osgi.inventory.api.InventoryService;
import com.autocare.osgi.inventory.api.LowStockAlert;
import com.autocare.osgi.inventory.api.Part;
import com.autocare.osgi.inventory.api.PartUsage;
import com.autocare.osgi.inventory.api.PurchaseOrder;
import com.autocare.osgi.inventory.api.PurchaseOrderLine;
import com.autocare.osgi.inventory.api.StockMovement;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.util.List;
import java.util.Map;

/**
 * Gogo shell commands for Module 4. The commands only know the {@link InventoryService} interface, which
 * Declarative Services injects from the service registry ({@code @Reference}).
 *
 * <pre>
 * inventory:parts                                     list parts and stock
 * inventory:fits Perodua Myvi 2021                    UC1 parts that fit a vehicle
 * inventory:compat BRK-PAD-SGF Proton Persona 2016 2025   UC1 add a compatibility
 * inventory:use WO-1 Perodua Myvi 2021 BRK-PAD-MY3F 1 UC2 use a part, stock is deducted
 * inventory:usage WO-1                                UC2 parts on a work order
 * inventory:lowstock                                  UC3 low-stock alerts
 * inventory:pos                                       UC4 list purchase orders
 * inventory:pocreate "KL Auto Parts Sdn Bhd"          UC4 new draft
 * inventory:poadd PO-2026-0002 BRK-PAD-MY3F 8         UC4 add a line
 * inventory:podraft                                   UC4 drafts from low-stock alerts
 * inventory:posubmit PO-2026-0002                     UC4 send to supplier
 * inventory:receive PO-2026-0001 BAT-NS40ZL 4         UC5 goods received (partial allowed)
 * inventory:ledger BAT-NS40ZL                         stock movements of a part
 * </pre>
 */
@Component(
        service = InventoryCommands.class,
        property = {
                "osgi.command.scope=inventory",
                "osgi.command.function=parts",
                "osgi.command.function=fits",
                "osgi.command.function=compat",
                "osgi.command.function=use",
                "osgi.command.function=usage",
                "osgi.command.function=lowstock",
                "osgi.command.function=pos",
                "osgi.command.function=pocreate",
                "osgi.command.function=poadd",
                "osgi.command.function=podraft",
                "osgi.command.function=posubmit",
                "osgi.command.function=receive",
                "osgi.command.function=ledger"
        })
public class InventoryCommands {

    @Reference
    private InventoryService inventory;

    public void parts() {
        System.out.printf("%-14s %-40s %8s %6s%n", "PART NO.", "NAME", "ON HAND", "LEVEL");
        for (Part p : inventory.listParts()) {
            System.out.printf("%-14s %-40s %8d %6d%s%n", p.getPartNumber(), p.getName(), p.getQuantityOnHand(),
                    p.getReorderLevel(), p.isLowStock() ? "  LOW" : "");
        }
    }

    public void fits(String make, String model, int year) {
        List<Part> found = inventory.findCompatibleParts(make, model, year);
        System.out.println(found.size() + " part(s) fit " + make + " " + model + " " + year + ":");
        found.forEach(p -> System.out.printf("  %-14s %-40s %d in stock%n", p.getPartNumber(), p.getName(),
                p.getQuantityOnHand()));
    }

    public void compat(String partNumber, String make, String model, int yearFrom, int yearTo) {
        run(() -> {
            inventory.addCompatibility(partNumber, make, model, yearFrom, yearTo);
            System.out.println(partNumber + " now fits " + make + " " + model + " " + yearFrom + "-" + yearTo);
        });
    }

    public void use(String workOrderRef, String make, String model, int year, String partNumber, int quantity) {
        run(() -> {
            PartUsage u = inventory.usePart(workOrderRef, make, model, year, partNumber, quantity);
            Part p = inventory.findPart(partNumber).orElseThrow();
            System.out.println(u.quantity() + " x " + u.partNumber() + " used on " + workOrderRef
                    + ". Stock left: " + p.getQuantityOnHand() + (p.isLowStock() ? " (LOW STOCK)" : ""));
        });
    }

    public void usage(String workOrderRef) {
        inventory.partsUsedOn(workOrderRef).forEach(u -> System.out.printf("  %-14s x%-3d RM %s%n",
                u.partNumber(), u.quantity(), u.lineTotal()));
        System.out.println("Parts total for " + workOrderRef + ": RM " + inventory.partsTotal(workOrderRef));
    }

    public void lowstock() {
        List<LowStockAlert> alerts = inventory.lowStockAlerts();
        if (alerts.isEmpty()) {
            System.out.println("No low-stock alerts.");
            return;
        }
        System.out.printf("%-14s %8s %6s %9s %10s  %s%n", "PART NO.", "ON HAND", "LEVEL", "ON ORDER", "SUGGEST", "SUPPLIER");
        for (LowStockAlert a : alerts) {
            System.out.printf("%-14s %8d %6d %9d %10s  %s%n", a.partNumber(), a.quantityOnHand(), a.reorderLevel(),
                    a.onOrder(), a.alreadyCovered() ? "covered" : String.valueOf(a.suggestedQuantity()),
                    a.preferredSupplier());
        }
    }

    public void pos() {
        for (PurchaseOrder po : inventory.listPurchaseOrders()) {
            System.out.printf("%s  %-28s %-18s RM %s%n", po.getPoNumber(), po.getSupplier(), po.getStatus(), po.total());
            for (PurchaseOrderLine l : po.getLines()) {
                System.out.printf("      %-14s ordered %3d, received %3d%n", l.getPart().getPartNumber(),
                        l.getQuantityOrdered(), l.getQuantityReceived());
            }
        }
    }

    public void pocreate(String supplier) {
        run(() -> System.out.println("Draft " + inventory.createPurchaseOrder(supplier).getPoNumber() + " created"));
    }

    public void poadd(String poNumber, String partNumber, int quantity) {
        run(() -> {
            inventory.addPurchaseOrderLine(poNumber, partNumber, quantity);
            System.out.println("Added " + quantity + " x " + partNumber + " to " + poNumber);
        });
    }

    public void podraft() {
        List<PurchaseOrder> drafts = inventory.draftPurchaseOrdersFromLowStock();
        if (drafts.isEmpty()) {
            System.out.println("Nothing to order: low-stock parts are already on open purchase orders.");
        }
        drafts.forEach(po -> System.out.println("Draft " + po.getPoNumber() + " for " + po.getSupplier()
                + " with " + po.getLines().size() + " line(s)"));
    }

    public void posubmit(String poNumber) {
        run(() -> System.out.println(poNumber + " is now " + inventory.submitPurchaseOrder(poNumber).getStatus()));
    }

    public void receive(String poNumber, String partNumber, int quantity) {
        run(() -> {
            PurchaseOrder po = inventory.receiveGoods(poNumber, Map.of(partNumber, quantity));
            System.out.println("Received " + quantity + " x " + partNumber + ". " + poNumber + " is now "
                    + po.getStatus() + ". Stock: " + inventory.findPart(partNumber).orElseThrow().getQuantityOnHand());
        });
    }

    public void ledger(String partNumber) {
        for (StockMovement m : inventory.movements(partNumber)) {
            System.out.printf("  %-17s %+5d  balance %4d  %s%n", m.type(), m.change(), m.balanceAfter(), m.reference());
        }
    }

    private static void run(Runnable action) {
        try {
            action.run();
        } catch (InventoryException e) {
            System.out.println("Refused: " + e.getMessage());
        }
    }
}
