package rs.milutinovic.carservice.vehicle;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.common.exception.ResourceNotFoundException;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerRepository;
import rs.milutinovic.carservice.vehicle.dto.VehicleRequest;
import rs.milutinovic.carservice.workorder.WorkOrder;
import rs.milutinovic.carservice.workorder.WorkOrderService;
import rs.milutinovic.carservice.workorder.WorkOrderStatus;
import rs.milutinovic.carservice.workorder.dto.CreateWorkOrderRequest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Module 1 use cases 3 (owner update), 4 (expiry alerts) and 5 (mileage log) against the real database.
 */
@SpringBootTest
@AutoConfigureMockMvc // not used here, but lets this class share one application context with the page tests
@Transactional
class VehicleRecordsIntegrationTest {

    private static final LocalDate TODAY = LocalDate.now();

    @Autowired private OwnershipTransferService transferService;
    @Autowired private ExpiryService expiryService;
    @Autowired private MileageService mileageService;
    @Autowired private VehicleService vehicleService;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private WorkOrderService workOrderService;

    private Customer seller;
    private Customer buyer;
    private Vehicle car;

    @BeforeEach
    void setUp() {
        seller = customer("seller");
        buyer = customer("buyer");
        car = vehicleRepository.save(Vehicle.builder().customer(seller).make("Honda").model("City").year(2020)
                .vin("TESTVEHREC0000001").licensePlate("TST1001").build());
    }

    private Customer customer(String name) {
        return customerRepository.save(Customer.builder().firstName(name).lastName("Test")
                .email(name + "@records.example").phone("012-0000000").build());
    }

    private OwnershipTransfer transferTo(Customer newOwner, String reference, LocalDate date) {
        return transferService.transfer(car.getId(), newOwner.getId(), reference, date, "advisor@example.com");
    }

    // ---------- Use case 3: update owner after a JPJ transfer ----------

    @Test
    void transfer_changesTheOwner_andKeepsHistory() {
        transferTo(buyer, " JPJ-123 ", TODAY.minusDays(1));

        assertThat(vehicleService.getById(car.getId()).getCustomer()).isEqualTo(buyer);
        assertThat(transferService.historyOf(car.getId())).singleElement().satisfies(t -> {
            assertThat(t.getFromCustomer()).isEqualTo(seller);
            assertThat(t.getToCustomer()).isEqualTo(buyer);
            assertThat(t.getJpjReference()).isEqualTo("JPJ-123");
            assertThat(t.getTransferDate()).isEqualTo(TODAY.minusDays(1));
            assertThat(t.getRecordedBy()).isEqualTo("advisor@example.com");
        });
    }

    @Test
    void transfer_rejectsSameOwner_blankReference_andFutureDate() {
        assertThatThrownBy(() -> transferTo(seller, "JPJ-1", TODAY)).hasMessageContaining("different");
        assertThatThrownBy(() -> transferTo(buyer, "  ", TODAY)).hasMessageContaining("JPJ transfer reference");
        assertThatThrownBy(() -> transferTo(buyer, "JPJ-1", TODAY.plusDays(1))).hasMessageContaining("future");
        assertThat(car.getCustomer()).isEqualTo(seller);
        assertThat(transferService.historyOf(car.getId())).isEmpty();
    }

    @Test
    void transfer_isBlockedByAnOpenWorkOrder_untilItIsClosed() {
        WorkOrder open = workOrderService.create(new CreateWorkOrderRequest(car.getId(), null));
        assertThatThrownBy(() -> transferTo(buyer, "JPJ-1", TODAY))
                .isInstanceOf(InvalidStateException.class).hasMessageContaining("open work order");

        workOrderService.changeStatus(open.getId(), WorkOrderStatus.CANCELLED);
        transferTo(buyer, "JPJ-1", TODAY);
        assertThat(car.getCustomer()).isEqualTo(buyer);
    }

    @Test
    void editingAVehicle_cannotChangeItsOwner() {
        assertThatThrownBy(() -> vehicleService.update(car.getId(),
                new VehicleRequest(buyer.getId(), "Honda", "City", 2020, car.getVin(), car.getLicensePlate())))
                .isInstanceOf(InvalidStateException.class).hasMessageContaining("JPJ transfer");
    }

    @Test
    void afterTransfer_theOldOwnerNoLongerFindsTheVehicle() {
        transferTo(buyer, "JPJ-1", TODAY);
        assertThat(vehicleService.getOwnedBy(car.getId(), buyer.getId())).isEqualTo(car);
        assertThatThrownBy(() -> vehicleService.getOwnedBy(car.getId(), seller.getId()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- Use case 4: road tax and insurance expiry ----------

    @Test
    void alerts_listExpiredAndDueSoonDocuments_mostUrgentFirst() {
        car.setRoadTaxExpiry(TODAY.plusDays(30));
        car.setInsuranceExpiry(TODAY.minusDays(1));
        vehicleRepository.saveAndFlush(car);

        assertThat(expiryService.alerts()).filteredOn(a -> a.vehicle().equals(car))
                .extracting(DocumentExpiry::document, DocumentExpiry::status)
                .containsExactly(tuple(VehicleDocument.INSURANCE, ExpiryStatus.EXPIRED),
                        tuple(VehicleDocument.ROAD_TAX, ExpiryStatus.DUE_SOON));
    }

    @Test
    void renewal_clearsTheAlert_andMustBeInTheFuture() {
        car.setRoadTaxExpiry(TODAY.minusDays(3));
        assertThatThrownBy(() -> expiryService.renew(car.getId(), VehicleDocument.ROAD_TAX, TODAY))
                .hasMessageContaining("future");

        expiryService.renew(car.getId(), VehicleDocument.ROAD_TAX, TODAY.plusYears(1));
        vehicleRepository.flush();
        assertThat(expiryService.alerts()).noneMatch(a -> a.vehicle().equals(car));
        assertThat(car.getInsuranceExpiry()).isNull();
    }

    // ---------- Use case 5: mileage log ----------

    @Test
    void mileage_cannotGoBackwards_evenWhenAddedLate() {
        mileageService.addReading(car.getId(), 10_000, TODAY.minusDays(20), null, true);
        mileageService.addReading(car.getId(), 12_000, TODAY, null, false);

        assertThatThrownBy(() -> mileageService.addReading(car.getId(), 11_999, TODAY, null, false))
                .hasMessageContaining("lower than the 12000 km");
        assertThatThrownBy(() -> mileageService.addReading(car.getId(), 12_001, TODAY.minusDays(5), null, false))
                .hasMessageContaining("higher than the 12000 km");
        mileageService.addReading(car.getId(), 11_000, TODAY.minusDays(10), "added late", false);
        assertThat(mileageService.readingsOf(car.getId())).extracting(MileageReading::getKm)
                .containsExactly(10_000, 11_000, 12_000);
        assertThat(mileageService.predictNextService(car).kmPerDay()).isEqualTo(100.0);
    }

    @Test
    void mileage_rejectsFutureDates_andImpossibleValues() {
        assertThatThrownBy(() -> mileageService.addReading(car.getId(), 1, TODAY.plusDays(1), null, false))
                .hasMessageContaining("future");
        assertThatThrownBy(() -> mileageService.addReading(car.getId(), -1, TODAY, null, false))
                .isInstanceOf(InvalidStateException.class);
    }
}
