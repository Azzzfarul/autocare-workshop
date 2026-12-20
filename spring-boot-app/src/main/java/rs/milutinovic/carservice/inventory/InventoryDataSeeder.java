package rs.milutinovic.carservice.inventory;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.inventory.dto.NewPartForm;
import rs.milutinovic.carservice.vehicle.VehicleRepository;
import rs.milutinovic.carservice.workorder.WorkOrderRepository;
import rs.milutinovic.carservice.workorder.WorkOrderService;
import rs.milutinovic.carservice.workorder.dto.CreateWorkOrderRequest;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Demo data for Module 4: suppliers, parts with car-model compatibility, a few parts already low on stock,
 * and one purchase order on its way. Runs after the other seeders (ApplicationReadyEvent), only on an empty store.
 */
@Component
@RequiredArgsConstructor
public class InventoryDataSeeder {

    private final SupplierRepository supplierRepository;
    private final PartRepository partRepository;
    private final PartCatalogService catalogService;
    private final PurchaseOrderService purchaseOrderService;
    private final VehicleRepository vehicleRepository;
    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderService workOrderService;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seed() {
        if (partRepository.count() > 0) {
            return;
        }
        Supplier autoParts = supplierRepository.save(Supplier.builder()
                .name("KL Auto Parts Sdn Bhd").contactPerson("Mr. Lim").phone("03-7781 2200")
                .email("sales@klautoparts.example").leadTimeDays(2).build());
        Supplier lubricants = supplierRepository.save(Supplier.builder()
                .name("Petra Lubricants Trading").contactPerson("Pn. Aishah").phone("03-5512 9090")
                .email("orders@petralube.example").leadTimeDays(1).build());
        Supplier electrical = supplierRepository.save(Supplier.builder()
                .name("Sinar Battery & Electrical").contactPerson("Mr. Raj").phone("04-226 3311")
                .email("raj@sinarbattery.example").leadTimeDays(4).build());

        Part oil = part("OIL-5W30-4L", "Fully Synthetic Engine Oil 5W-30 (4L)", PartCategory.ENGINE_OIL,
                "95.00", "140.00", 24, 8, 24, true, lubricants);
        Part oilFilterPerodua = part("FLT-OIL-PD01", "Oil Filter (Perodua)", PartCategory.FILTER,
                "9.50", "18.00", 3, 5, 20, false, autoParts);
        Part oilFilterProton = part("FLT-OIL-PR01", "Oil Filter (Proton)", PartCategory.FILTER,
                "10.00", "19.00", 14, 5, 20, false, autoParts);
        Part airFilterMyvi = part("FLT-AIR-MY3", "Engine Air Filter Myvi", PartCategory.FILTER,
                "22.00", "38.00", 9, 4, 10, false, autoParts);
        Part padsMyvi = part("BRK-PAD-MY3F", "Front Brake Pads Myvi / Axia", PartCategory.BRAKE,
                "68.00", "120.00", 2, 4, 8, false, autoParts);
        Part padsSaga = part("BRK-PAD-SGF", "Front Brake Pads Saga / Persona", PartCategory.BRAKE,
                "60.00", "110.00", 6, 4, 8, false, autoParts);
        Part padsVios = part("BRK-PAD-VIF", "Front Brake Pads Vios / Yaris", PartCategory.BRAKE,
                "85.00", "150.00", 5, 3, 6, false, autoParts);
        Part battery = part("BAT-NS40ZL", "Battery NS40ZL Maintenance-Free", PartCategory.BATTERY,
                "165.00", "250.00", 0, 2, 6, false, electrical);
        Part battery55 = part("BAT-NS60L", "Battery NS60L Maintenance-Free", PartCategory.BATTERY,
                "210.00", "310.00", 4, 2, 4, false, electrical);
        Part wiper = part("WIP-BLD-18", "Wiper Blade 18\"", PartCategory.OTHER,
                "12.00", "25.00", 30, 10, 30, true, autoParts);

        compat(oilFilterPerodua, "Perodua", "Myvi", 2011, 2025);
        compat(oilFilterPerodua, "Perodua", "Axia", 2014, 2025);
        compat(oilFilterPerodua, "Perodua", "Bezza", 2016, 2025);
        compat(oilFilterProton, "Proton", "Saga", 2016, 2025);
        compat(oilFilterProton, "Proton", "Persona", 2016, 2025);
        compat(oilFilterProton, "Proton", "Iriz", 2014, 2025);
        compat(airFilterMyvi, "Perodua", "Myvi", 2018, 2025);
        compat(padsMyvi, "Perodua", "Myvi", 2018, 2025);
        compat(padsMyvi, "Perodua", "Axia", 2014, 2025);
        compat(padsSaga, "Proton", "Saga", 2016, 2025);
        compat(padsSaga, "Proton", "Persona", 2016, 2025);
        compat(padsVios, "Toyota", "Vios", 2013, 2025);
        compat(padsVios, "Toyota", "Yaris", 2019, 2025);
        compat(battery, "Perodua", "Myvi", 2011, 2025);
        compat(battery, "Perodua", "Axia", 2014, 2025);
        compat(battery, "Proton", "Saga", 2016, 2025);
        compat(battery55, "Toyota", "Vios", 2013, 2025);
        compat(battery55, "Honda", "City", 2014, 2025);

        // A purchase order already sent to the battery supplier, so "receive goods" can be demonstrated.
        PurchaseOrder po = purchaseOrderService.createDraft(electrical.getId(), "Monthly battery restock");
        purchaseOrderService.addLine(po.getId(), battery.getId(), 6);
        purchaseOrderService.addLine(po.getId(), battery55.getId(), 2);
        purchaseOrderService.submit(po.getId());

        // One open work order to try "use parts on a work order", if a vehicle exists and no work order does.
        if (workOrderRepository.count() == 0) {
            vehicleRepository.findAll().stream().findFirst().ifPresent(v ->
                    workOrderService.create(new CreateWorkOrderRequest(v.getId(), "Demo job: brake noise and service")));
        }
    }

    private Part part(String number, String name, PartCategory category, String cost, String price,
                      int stock, int reorderLevel, int reorderQty, boolean universal, Supplier supplier) {
        return catalogService.createPart(new NewPartForm(number, name, category, new BigDecimal(cost),
                new BigDecimal(price), stock, reorderLevel, reorderQty, universal, supplier.getId()));
    }

    private void compat(Part part, String make, String model, int from, int to) {
        catalogService.addCompatibility(part.getId(), make, model, from, to);
    }
}
