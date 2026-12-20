package rs.milutinovic.carservice.inventory;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerRepository;
import rs.milutinovic.carservice.inventory.dto.NewPartForm;
import rs.milutinovic.carservice.vehicle.Vehicle;
import rs.milutinovic.carservice.vehicle.VehicleRepository;
import rs.milutinovic.carservice.workorder.WorkOrder;
import rs.milutinovic.carservice.workorder.WorkOrderService;
import rs.milutinovic.carservice.workorder.WorkOrderStatus;
import rs.milutinovic.carservice.workorder.dto.CreateWorkOrderRequest;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the five Module 4 use cases against the real services and H2 database:
 * catalogue + compatibility, use parts on a work order, low-stock alert, purchase order, goods received.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "ADMIN")
class InventoryFlowIntegrationTest {

    @Autowired private PartCatalogService catalogService;
    @Autowired private StockService stockService;
    @Autowired private PurchaseOrderService purchaseOrderService;
    @Autowired private SupplierRepository supplierRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private WorkOrderService workOrderService;
    @Autowired private MockMvc mockMvc;

    private final String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();

    private Vehicle vehicle(String make, String model, int year) {
        Customer c = customerRepository.save(Customer.builder().firstName("Test").lastName("Owner")
                .email("owner-" + tag + "@example.com").phone("012-0000000").build());
        return vehicleRepository.save(Vehicle.builder().customer(c).make(make).model(model).year(year)
                .vin(("VIN" + tag + "00000000000").substring(0, 17)).licensePlate("T" + tag).build());
    }

    private Part part(int stock, int reorderLevel, Supplier supplier) {
        return catalogService.createPart(new NewPartForm("TST-" + tag + "-" + stock + reorderLevel, "Test brake pads",
                PartCategory.BRAKE, new BigDecimal("50.00"), new BigDecimal("90.00"), stock, reorderLevel, 10,
                false, supplier == null ? null : supplier.getId()));
    }

    private Supplier supplier() {
        return supplierRepository.save(Supplier.builder().name("Test Supplier " + tag).leadTimeDays(2).build());
    }

    @Test
    void useCase1_compatibleSearch_findsOnlyPartsThatFit() {
        Vehicle myvi = vehicle("Perodua", "Myvi", 2021);
        Part pads = part(10, 2, null);
        catalogService.addCompatibility(pads.getId(), "Perodua", "Myvi", 2018, 2025);

        assertThat(catalogService.findCompatibleParts(myvi.getId(), PartCategory.BRAKE))
                .extracting(Part::getId).contains(pads.getId());
        assertThat(catalogService.findCompatibleParts("Honda", "City", 2021, PartCategory.BRAKE))
                .extracting(Part::getId).doesNotContain(pads.getId());
    }

    @Test
    void useCase1_overlappingCompatibility_isRejected() {
        Part pads = part(10, 2, null);
        catalogService.addCompatibility(pads.getId(), "Perodua", "Myvi", 2018, 2022);
        assertThatThrownBy(() -> catalogService.addCompatibility(pads.getId(), "perodua", "myvi", 2020, 2025))
                .hasMessageContaining("already has a compatibility entry");
    }

    @Test
    void useCase2_usingPartOnWorkOrder_deductsStockAndRecordsMovement() {
        Vehicle myvi = vehicle("Perodua", "Myvi", 2021);
        Part pads = part(5, 1, null);
        catalogService.addCompatibility(pads.getId(), "Perodua", "Myvi", 2018, 2025);
        WorkOrder wo = workOrderService.create(new CreateWorkOrderRequest(myvi.getId(), "brakes"));

        stockService.usePartOnWorkOrder(wo.getId(), pads.getId(), 2);

        assertThat(pads.getQuantityOnHand()).isEqualTo(3);
        assertThat(stockService.partsTotal(wo.getId())).isEqualByComparingTo("180.00");
        assertThat(stockService.movementsFor(pads.getId()))
                .anySatisfy(m -> {
                    assertThat(m.getType()).isEqualTo(StockMovementType.WORK_ORDER_USAGE);
                    assertThat(m.getQuantityChange()).isEqualTo(-2);
                    assertThat(m.getBalanceAfter()).isEqualTo(3);
                });
    }

    @Test
    void useCase2_rejectsIncompatiblePart_insufficientStock_andClosedWorkOrder() {
        Vehicle city = vehicle("Honda", "City", 2019);
        Part myviPads = part(5, 1, null);
        catalogService.addCompatibility(myviPads.getId(), "Perodua", "Myvi", 2018, 2025);
        WorkOrder wo = workOrderService.create(new CreateWorkOrderRequest(city.getId(), "brakes"));

        assertThatThrownBy(() -> stockService.usePartOnWorkOrder(wo.getId(), myviPads.getId(), 1))
                .isInstanceOf(InvalidStateException.class).hasMessageContaining("does not fit");

        catalogService.addCompatibility(myviPads.getId(), "Honda", "City", 2014, 2025);
        assertThatThrownBy(() -> stockService.usePartOnWorkOrder(wo.getId(), myviPads.getId(), 6))
                .isInstanceOf(InvalidStateException.class).hasMessageContaining("Not enough stock");

        workOrderService.changeStatus(wo.getId(), WorkOrderStatus.CANCELLED);
        assertThatThrownBy(() -> stockService.usePartOnWorkOrder(wo.getId(), myviPads.getId(), 1))
                .isInstanceOf(InvalidStateException.class).hasMessageContaining("open work orders");
        assertThat(myviPads.getQuantityOnHand()).isEqualTo(5);
    }

    @Test
    void useCase2_returningUnusedParts_putsThemBackInStock() {
        Vehicle myvi = vehicle("Perodua", "Myvi", 2021);
        Part pads = part(5, 1, null);
        pads.setUniversal(true);
        WorkOrder wo = workOrderService.create(new CreateWorkOrderRequest(myvi.getId(), "brakes"));
        WorkOrderPart used = stockService.usePartOnWorkOrder(wo.getId(), pads.getId(), 3);

        stockService.returnPartFromWorkOrder(used.getId(), 1);

        assertThat(pads.getQuantityOnHand()).isEqualTo(3);
        assertThat(used.getQuantity()).isEqualTo(2);
    }

    @Test
    void useCases3to5_lowStockAlert_draftPo_submit_receive() {
        Supplier supplier = supplier();
        Part low = part(1, 3, supplier);   // 1 on hand, reorder level 3 -> alert

        LowStockAlert alert = stockService.lowStockAlerts().stream()
                .filter(a -> a.part().getId().equals(low.getId())).findFirst().orElseThrow();
        assertThat(alert.suggestedQuantity()).isEqualTo(10);

        // UC4: draft from alerts, one PO for this supplier with the suggested quantity
        PurchaseOrder po = purchaseOrderService.generateDraftsFromLowStock().stream()
                .filter(p -> p.getSupplier().getId().equals(supplier.getId())).findFirst().orElseThrow();
        assertThat(po.getLines()).singleElement().satisfies(l -> assertThat(l.getQuantityOrdered()).isEqualTo(10));
        purchaseOrderService.submit(po.getId());

        // now it is on order, so the alert says "already covered" and no new draft is made for it
        LowStockAlert covered = stockService.lowStockAlerts().stream()
                .filter(a -> a.part().getId().equals(low.getId())).findFirst().orElseThrow();
        assertThat(covered.onOrder()).isEqualTo(10);
        assertThat(covered.alreadyCovered()).isTrue();

        // UC5: partial delivery, then the rest
        Long lineId = po.getLines().get(0).getId();
        purchaseOrderService.receiveGoods(po.getId(), Map.of(lineId, 4), "DN-1");
        assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.PARTIALLY_RECEIVED);
        assertThat(low.getQuantityOnHand()).isEqualTo(5);

        purchaseOrderService.receiveGoods(po.getId(), Map.of(lineId, 6), "DN-2");
        assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.RECEIVED);
        assertThat(low.getQuantityOnHand()).isEqualTo(11);
        assertThat(low.isLowStock()).isFalse();
        assertThat(purchaseOrderService.receiptsFor(po.getId())).hasSize(2);
    }

    @Test
    void inventoryPagesRender() throws Exception {
        mockMvc.perform(get("/inventory")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Low-stock alerts")));
        mockMvc.perform(get("/inventory/work-orders")).andExpect(status().isOk());
        mockMvc.perform(get("/inventory/purchase-orders")).andExpect(status().isOk());
        mockMvc.perform(get("/inventory/parts/new")).andExpect(status().isOk());
        Part p = catalogService.listParts().get(0);
        mockMvc.perform(get("/inventory/parts/{id}", p.getId())).andExpect(status().isOk());
        PurchaseOrder po = purchaseOrderService.listPurchaseOrders().get(0);
        mockMvc.perform(get("/inventory/purchase-orders/{id}", po.getId())).andExpect(status().isOk());
    }

    @Test
    void newPartForm_withCheckboxUnticked_savesThePart() throws Exception {
        // browsers send nothing for an unticked checkbox; this used to fail binding
        mockMvc.perform(post("/inventory/parts").with(csrf())
                        .param("partNumber", "FORM-" + tag).param("name", "Form part")
                        .param("category", "BRAKE").param("unitCost", "10").param("sellingPrice", "20")
                        .param("openingStock", "3").param("reorderLevel", "1").param("reorderQuantity", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/inventory/parts/*"));
        assertThat(catalogService.listParts()).anyMatch(p -> p.getPartNumber().equals("FORM-" + tag) && !p.isUniversal());
    }

    @Test
    void receiveForm_withDecimalQuantity_showsMessageInsteadOfErrorPage() throws Exception {
        Supplier supplier = supplier();
        Part pads = part(1, 3, supplier);
        PurchaseOrder po = purchaseOrderService.createDraft(supplier.getId(), null);
        purchaseOrderService.addLine(po.getId(), pads.getId(), 5);
        purchaseOrderService.submit(po.getId());
        Long lineId = po.getLines().get(0).getId();

        mockMvc.perform(post("/inventory/purchase-orders/{id}/receive", po.getId()).with(csrf()).param("qty_" + lineId, "2.5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("errorMessage", containsString("whole numbers")));
        assertThat(pads.getQuantityOnHand()).isEqualTo(1);
    }

    @Test
    void removeCompatibility_thatDoesNotExist_showsMessageInsteadOfErrorPage() throws Exception {
        Part pads = part(4, 1, null);
        mockMvc.perform(post("/inventory/parts/{id}/compatibility/{c}/delete", pads.getId(), 999_999L).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));
    }
}
