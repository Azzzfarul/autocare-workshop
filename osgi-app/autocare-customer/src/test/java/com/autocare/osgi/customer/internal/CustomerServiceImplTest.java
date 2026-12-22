package com.autocare.osgi.customer.internal;

import com.autocare.osgi.customer.api.CustomerException;
import com.autocare.osgi.customer.api.DocumentExpiry;
import com.autocare.osgi.customer.api.ExpiryStatus;
import com.autocare.osgi.customer.api.OwnershipTransfer;
import com.autocare.osgi.customer.api.ServicePrediction;
import com.autocare.osgi.customer.api.ServiceRecord;
import com.autocare.osgi.customer.api.VehicleDocument;
import com.autocare.osgi.customer.api.WorkOrderLookup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plain unit tests: no OSGi framework needed, DS would call activate() and set the reference the same way. */
class CustomerServiceImplTest {

    private static final long INSYIRAH = 1;
    private static final long AHMAD = 2;
    private static final String MYVI = "VKA8821";
    private static final String SAGA = "SAG2113";
    private static final LocalDate TODAY = LocalDate.now();

    private CustomerServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CustomerServiceImpl();
        service.activate(); // loads the demo data
    }

    // ----- UC1.5 -----

    @Test
    void customers_canBeAddedFoundChangedAndDeleted() {
        long id = service.addCustomer("Mei", "Ling", "mei@example.com", "016-7778899").id();
        assertEquals(id, service.searchCustomers("ling").get(0).id());
        assertEquals(AHMAD, service.searchCustomers("vka88").get(0).id()); // by plate

        service.updateCustomer(id, "Mei", "Tan", "MEI@example.com", "016-7778899");
        assertEquals("Mei Tan", service.getCustomer(id).fullName());

        service.deleteCustomer(id);
        refused("No customer", () -> service.getCustomer(id));
    }

    @Test
    void customers_refuseBadOrDuplicateDetails() {
        refused("already exists", () -> service.addCustomer("A", "B", "AHMAD@example.com", "1"));
        refused("already exists", () -> service.updateCustomer(INSYIRAH, "A", "B", "ahmad@example.com", "1"));
        refused("required", () -> service.addCustomer(" ", "B", "b@example.com", "1"));
        refused("not a valid email", () -> service.addCustomer("A", "B", "nope", "1"));
        refused("still has vehicles", () -> service.deleteCustomer(AHMAD));
    }

    @Test
    void vehicles_canBeAddedChangedAndDeleted() {
        service.addVehicle(AHMAD, "wxy1234", "Honda", "City", 2020, "MRHGM6660LP000001");
        assertEquals(2, service.vehiclesOf(AHMAD).size());
        assertEquals(2021, service.updateVehicle("WXY1234", "Honda", "City", 2021, "MRHGM6660LP000001").year());
        service.deleteVehicle("WXY1234");
        assertEquals(1, service.vehiclesOf(AHMAD).size());
    }

    @Test
    void vehicles_refuseBadOrDuplicateDetails() {
        String vin = "MRHGM6660LP000001";
        refused("already exists", () -> service.addVehicle(AHMAD, "sag2113", "Honda", "City", 2020, vin));
        refused("already exists", () -> service.addVehicle(AHMAD, "WXY1234", "Honda", "City", 2020, "PL123456789012345"));
        refused("17 letters", () -> service.addVehicle(AHMAD, "WXY1234", "Honda", "City", 2020, "SHORT"));
        refused("year", () -> service.addVehicle(AHMAD, "WXY1234", "Honda", "City", 1900, vin));
        refused("No customer", () -> service.addVehicle(99, "WXY1234", "Honda", "City", 2020, vin));
        refused("history", () -> service.deleteVehicle(MYVI));
    }

    // ----- UC1.6 -----

    @Test
    void transfer_changesTheOwnerAndKeepsTheHistory() {
        service.workOrders = workOrders(false);
        service.transferOwner(MYVI, INSYIRAH, " JPJ-1 ", TODAY, "advisor@example.com");

        assertEquals(INSYIRAH, service.getVehicle(MYVI).ownerId());
        assertEquals(new OwnershipTransfer(MYVI, "Ahmad Zulkifli", "Nur Insyirah", TODAY, "JPJ-1", "advisor@example.com", true),
                service.ownershipHistory(MYVI).get(0));
        refused("ownership history", () -> service.deleteCustomer(AHMAD));
    }

    @Test
    void transfer_refusesBrokenRulesAndLeavesTheOwner() {
        refused("different", () -> service.transferOwner(MYVI, AHMAD, "JPJ-1", TODAY, "x"));
        refused("reference", () -> service.transferOwner(MYVI, INSYIRAH, " ", TODAY, "x"));
        refused("future", () -> service.transferOwner(MYVI, INSYIRAH, "JPJ-1", TODAY.plusDays(1), "x"));
        service.workOrders = workOrders(true);
        refused("open work order", () -> service.transferOwner(MYVI, INSYIRAH, "JPJ-1", TODAY, "x"));

        assertEquals(AHMAD, service.getVehicle(MYVI).ownerId());
        assertTrue(service.ownershipHistory(MYVI).isEmpty());
    }

    @Test
    void withoutTheWorkOrderModule_transferSaysItCouldNotCheck_andHistoryIsUnavailable() {
        assertFalse(service.transferOwner(MYVI, INSYIRAH, "JPJ-1", TODAY, "x").workOrdersChecked());
        assertTrue(service.serviceHistory(MYVI).isEmpty());

        service.workOrders = workOrders(false);
        assertEquals("WO-1", service.serviceHistory(MYVI).orElseThrow().get(0).workOrderNumber());
    }

    // ----- UC1.3 -----

    @Test
    void alerts_listExpiredThenDueSoon_andStopAfterRenewal() {
        List<DocumentExpiry> alerts = service.expiryAlerts(service.searchVehicles(""));
        assertEquals(List.of(SAGA, MYVI), alerts.stream().map(DocumentExpiry::plate).toList());
        assertEquals(List.of(ExpiryStatus.EXPIRED, ExpiryStatus.DUE_SOON), alerts.stream().map(DocumentExpiry::status).toList());

        refused("future", () -> service.renewDocument(SAGA, VehicleDocument.INSURANCE, TODAY));
        service.renewDocument(SAGA, VehicleDocument.INSURANCE, TODAY.plusYears(1));
        assertTrue(service.expiryAlerts(List.of(service.getVehicle(SAGA))).isEmpty());
        assertEquals(TODAY.plusMonths(4), service.getVehicle(SAGA).roadTaxExpiry()); // the other date is untouched
    }

    @Test
    void expiryStatus_boundaries() {
        assertEquals(ExpiryStatus.NOT_RECORDED, ExpiryStatus.of(null, TODAY));
        assertEquals(ExpiryStatus.EXPIRED, ExpiryStatus.of(TODAY.minusDays(1), TODAY));
        assertEquals(ExpiryStatus.DUE_SOON, ExpiryStatus.of(TODAY, TODAY));
        assertEquals(ExpiryStatus.DUE_SOON, ExpiryStatus.of(TODAY.plusDays(30), TODAY));
        assertEquals(ExpiryStatus.OK, ExpiryStatus.of(TODAY.plusDays(31), TODAY));
    }

    // ----- UC1.4 -----

    @Test
    void mileage_mustFitBetweenTheReadingsAroundItsDate() {
        refused("lower", () -> service.addMileage(MYVI, 48_000, TODAY, "", false));
        refused("higher", () -> service.addMileage(MYVI, 46_000, TODAY.minusDays(90), "", false));
        refused("future", () -> service.addMileage(MYVI, 50_000, TODAY.plusDays(1), "", false));
        refused("between", () -> service.addMileage(MYVI, -1, TODAY, "", false));

        service.addMileage(MYVI, 43_000, TODAY.minusDays(90), "late entry", false);
        assertEquals(List.of(41_200, 43_000, 45_100, 48_700), service.mileageLog(MYVI).stream().map(r -> r.km()).toList());
    }

    @Test
    void prediction_usesMileageWhenThatComesFirst() {
        // serviced at 41,200 km; 7,500 km in 115 days is 65.2 a day, so the last 2,500 km take 39 days
        ServicePrediction p = service.predictNextService(MYVI);
        assertTrue(p.byMileage());
        assertEquals(51_200, p.dueKm());
        assertEquals(TODAY.minusDays(5).plusDays(39), p.dueDate());
    }

    @Test
    void prediction_stillUsesMileageRightAfterAService() {
        // 7,700 km in 120 days is 64.2 a day, so the next 10,000 km take 156 days
        service.addMileage(MYVI, 48_900, TODAY, "", true);
        ServicePrediction p = service.predictNextService(MYVI);
        assertTrue(p.byMileage());
        assertEquals(TODAY.plusDays(156), p.dueDate());
    }

    @Test
    void prediction_usesTimeWithFewerThanTwoReadings() {
        assertEquals(TODAY.plusMonths(6), service.predictNextService(SAGA).dueDate());
        assertNull(service.predictNextService(SAGA).dueKm());

        service.addMileage(SAGA, 20_000, TODAY.minusDays(10), "", true);
        ServicePrediction one = service.predictNextService(SAGA);
        assertFalse(one.byMileage());
        assertEquals(TODAY.minusDays(10).plusMonths(6), one.dueDate());
        assertEquals(30_000, one.dueKm());
    }

    private static WorkOrderLookup workOrders(boolean open) {
        return new WorkOrderLookup() {
            @Override
            public boolean hasOpenWorkOrder(String plate) {
                return open;
            }

            @Override
            public List<ServiceRecord> serviceHistory(String plate) {
                return List.of(new ServiceRecord("WO-1", TODAY, "Oil change", "COMPLETED"));
            }
        };
    }

    private static void refused(String reason, Executable action) {
        String message = assertThrows(CustomerException.class, action).getMessage();
        assertTrue(message.contains(reason), message);
    }
}
