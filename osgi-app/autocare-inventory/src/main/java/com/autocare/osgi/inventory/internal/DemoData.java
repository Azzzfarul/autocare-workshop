package com.autocare.osgi.inventory.internal;

import com.autocare.osgi.inventory.api.InventoryService;
import com.autocare.osgi.inventory.api.PurchaseOrder;

import java.math.BigDecimal;

/** Same demo parts as the Spring Boot version, so both component models can be shown side by side. */
final class DemoData {

    private DemoData() {
    }

    static void load(InventoryService inv) {
        String autoParts = "KL Auto Parts Sdn Bhd";
        String lubricants = "Petra Lubricants Trading";
        String electrical = "Sinar Battery & Electrical";

        add(inv, "OIL-5W30-4L", "Fully Synthetic Engine Oil 5W-30 (4L)", "ENGINE_OIL", "95.00", "140.00", 24, 8, 24, true, lubricants);
        add(inv, "FLT-OIL-PD01", "Oil Filter (Perodua)", "FILTER", "9.50", "18.00", 3, 5, 20, false, autoParts);
        add(inv, "FLT-OIL-PR01", "Oil Filter (Proton)", "FILTER", "10.00", "19.00", 14, 5, 20, false, autoParts);
        add(inv, "BRK-PAD-MY3F", "Front Brake Pads Myvi / Axia", "BRAKE", "68.00", "120.00", 2, 4, 8, false, autoParts);
        add(inv, "BRK-PAD-SGF", "Front Brake Pads Saga / Persona", "BRAKE", "60.00", "110.00", 6, 4, 8, false, autoParts);
        add(inv, "BAT-NS40ZL", "Battery NS40ZL Maintenance-Free", "BATTERY", "165.00", "250.00", 0, 2, 6, false, electrical);

        inv.addCompatibility("FLT-OIL-PD01", "Perodua", "Myvi", 2011, 2025);
        inv.addCompatibility("FLT-OIL-PD01", "Perodua", "Axia", 2014, 2025);
        inv.addCompatibility("FLT-OIL-PR01", "Proton", "Saga", 2016, 2025);
        inv.addCompatibility("BRK-PAD-MY3F", "Perodua", "Myvi", 2018, 2025);
        inv.addCompatibility("BRK-PAD-MY3F", "Perodua", "Axia", 2014, 2025);
        inv.addCompatibility("BRK-PAD-SGF", "Proton", "Saga", 2016, 2025);
        inv.addCompatibility("BAT-NS40ZL", "Perodua", "Myvi", 2011, 2025);
        inv.addCompatibility("BAT-NS40ZL", "Proton", "Saga", 2016, 2025);

        PurchaseOrder po = inv.createPurchaseOrder(electrical);
        inv.addPurchaseOrderLine(po.getPoNumber(), "BAT-NS40ZL", 6);
        inv.submitPurchaseOrder(po.getPoNumber());
    }

    private static void add(InventoryService inv, String number, String name, String category, String cost,
                            String price, int stock, int level, int qty, boolean universal, String supplier) {
        inv.addPart(number, name, category, new BigDecimal(cost), new BigDecimal(price), stock, level, qty,
                universal, supplier);
    }
}
