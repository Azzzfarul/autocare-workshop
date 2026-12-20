package com.autocare.osgi.inventory.internal;

import com.autocare.osgi.inventory.api.InventoryException;
import com.autocare.osgi.inventory.api.LowStockAlert;
import com.autocare.osgi.inventory.api.PurchaseOrder;
import com.autocare.osgi.inventory.api.PurchaseOrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plain unit tests of the bundle's service (no OSGi framework needed: DS would call activate() the same way). */
class InventoryServiceImplTest {

    private InventoryServiceImpl inventory;

    @BeforeEach
    void setUp() {
        inventory = new InventoryServiceImpl();
        inventory.activate(); // loads the demo data
    }

    @Test
    void compatibleSearch_returnsOnlyPartsForThatCar() {
        List<String> myvi = inventory.findCompatibleParts("Perodua", "Myvi", 2021).stream()
                .map(p -> p.getPartNumber()).toList();
        assertTrue(myvi.contains("BRK-PAD-MY3F"));
        assertTrue(myvi.contains("OIL-5W30-4L")); // universal
        assertTrue(!myvi.contains("BRK-PAD-SGF"));
    }

    @Test
    void usePart_deductsStock_andRefusesWrongCarOrTooMany() {
        inventory.usePart("WO-1", "Perodua", "Myvi", 2021, "BRK-PAD-MY3F", 1);
        assertEquals(1, inventory.findPart("BRK-PAD-MY3F").orElseThrow().getQuantityOnHand());
        assertEquals(new BigDecimal("120.00"), inventory.partsTotal("WO-1"));

        assertThrows(InventoryException.class,
                () -> inventory.usePart("WO-1", "Proton", "Saga", 2020, "BRK-PAD-MY3F", 1));
        assertThrows(InventoryException.class,
                () -> inventory.usePart("WO-1", "Perodua", "Myvi", 2021, "BRK-PAD-MY3F", 5));
    }

    @Test
    void lowStock_knowsWhatIsAlreadyOnOrder() {
        LowStockAlert battery = alert("BAT-NS40ZL");
        assertEquals(6, battery.onOrder());     // demo PO already ordered 6
        assertTrue(battery.alreadyCovered());

        LowStockAlert pads = alert("BRK-PAD-MY3F");
        assertEquals(8, pads.suggestedQuantity());
    }

    @Test
    void draftFromLowStock_thenSubmitAndReceiveInTwoDeliveries() {
        List<PurchaseOrder> drafts = inventory.draftPurchaseOrdersFromLowStock();
        PurchaseOrder po = drafts.stream().filter(d -> d.getSupplier().startsWith("KL Auto")).findFirst().orElseThrow();
        assertTrue(po.findLine("BRK-PAD-MY3F").isPresent());

        inventory.submitPurchaseOrder(po.getPoNumber());
        inventory.receiveGoods(po.getPoNumber(), Map.of("BRK-PAD-MY3F", 3));
        assertEquals(PurchaseOrderStatus.PARTIALLY_RECEIVED, po.getStatus());
        assertEquals(5, inventory.findPart("BRK-PAD-MY3F").orElseThrow().getQuantityOnHand());

        assertThrows(InventoryException.class,
                () -> inventory.receiveGoods(po.getPoNumber(), Map.of("BRK-PAD-MY3F", 99)));
    }

    @Test
    void cannotCancelAfterGoodsArrive() {
        PurchaseOrder demo = inventory.listPurchaseOrders().get(0);
        inventory.receiveGoods(demo.getPoNumber(), Map.of("BAT-NS40ZL", 2));
        assertThrows(InventoryException.class, () -> inventory.cancelPurchaseOrder(demo.getPoNumber()));
    }

    @Test
    void receiveGoods_withOneBadEntry_changesNothing() {
        PurchaseOrder demo = inventory.listPurchaseOrders().get(0); // BAT-NS40ZL x6, BAT-NS60L x2
        int before = inventory.findPart("BAT-NS40ZL").orElseThrow().getQuantityOnHand();
        Map<String, Integer> delivery = new LinkedHashMap<>();
        delivery.put("BAT-NS40ZL", 2);   // fine on its own
        delivery.put("BAT-NS60L", 99);   // more than ordered
        assertThrows(InventoryException.class, () -> inventory.receiveGoods(demo.getPoNumber(), delivery));

        assertEquals(before, inventory.findPart("BAT-NS40ZL").orElseThrow().getQuantityOnHand());
        assertEquals(0, demo.findLine("BAT-NS40ZL").orElseThrow().getQuantityReceived());
        assertEquals(PurchaseOrderStatus.ORDERED, demo.getStatus());
    }

    private LowStockAlert alert(String partNumber) {
        return inventory.lowStockAlerts().stream().filter(a -> a.partNumber().equals(partNumber))
                .findFirst().orElseThrow();
    }
}
