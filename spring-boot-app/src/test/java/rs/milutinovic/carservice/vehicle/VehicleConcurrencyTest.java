package rs.milutinovic.carservice.vehicle;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerRepository;

import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Two staff members changing the same vehicle at the same moment. The second change has to wait for the first one,
 * then follow the rules against the new data. Not transactional, because each change needs its own transaction.
 */
@SpringBootTest
@AutoConfigureMockMvc // not used here, but lets this class share one application context with the page tests
class VehicleConcurrencyTest {

    private static final LocalDate TODAY = LocalDate.now();

    @Autowired private OwnershipTransferService transferService;
    @Autowired private OwnershipTransferRepository transferRepository;
    @Autowired private MileageService mileageService;
    @Autowired private MileageReadingRepository readingRepository;
    @Autowired private ExpiryService expiryService;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private TransactionTemplate transaction;

    private Customer seller;
    private Customer buyer;
    private Vehicle car;

    @BeforeEach
    void setUp() {
        seller = customer("seller");
        buyer = customer("buyer");
        car = vehicleRepository.save(Vehicle.builder().customer(seller).make("Honda").model("City").year(2020)
                .vin("TESTVEHC0NC000001").licensePlate("TST2002").build());
    }

    @AfterEach
    void cleanUp() {
        transferRepository.deleteAll(transferService.historyOf(car.getId()));
        readingRepository.deleteAll(mileageService.readingsOf(car.getId()));
        vehicleRepository.deleteById(car.getId());
        customerRepository.deleteById(seller.getId());
        customerRepository.deleteById(buyer.getId());
    }

    private Customer customer(String name) {
        return customerRepository.save(Customer.builder().firstName(name).lastName("Test")
                .email(name + "@concurrency.example").phone("012-0000000").build());
    }

    private void transferToBuyer(String reference) {
        transferService.transfer(car.getId(), buyer.getId(), reference, TODAY, "advisor@example.com");
    }

    /** Runs {@code second} while {@code first} is done but not yet committed. */
    private void overlap(Runnable first, Runnable second) throws Exception {
        CountDownLatch firstDone = new CountDownLatch(1);
        CompletableFuture<Void> other = CompletableFuture.runAsync(() -> transaction.executeWithoutResult(status -> {
            first.run();
            vehicleRepository.flush();
            firstDone.countDown();
            pause();
        }));
        assertThat(firstDone.await(5, TimeUnit.SECONDS)).isTrue();
        try {
            second.run();
        } finally {
            other.get(5, TimeUnit.SECONDS);
        }
    }

    private static void pause() {
        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void secondTransfer_seesTheNewOwner() {
        assertThatThrownBy(() -> overlap(() -> transferToBuyer("JPJ-1"), () -> transferToBuyer("JPJ-2")))
                .hasMessageContaining("different from the current owner");
        assertThat(transferService.historyOf(car.getId())).hasSize(1);
    }

    @Test
    void secondReading_isCheckedAgainstTheFirst() {
        assertThatThrownBy(() -> overlap(
                () -> mileageService.addReading(car.getId(), 20_000, TODAY, null, false),
                () -> mileageService.addReading(car.getId(), 15_000, TODAY, null, false)))
                .hasMessageContaining("lower than the 20000 km");
        assertThat(mileageService.readingsOf(car.getId())).hasSize(1);
    }

    @Test
    void renewal_doesNotPutTheOldOwnerBack() throws Exception {
        overlap(() -> transferToBuyer("JPJ-1"),
                () -> expiryService.renew(car.getId(), VehicleDocument.ROAD_TAX, TODAY.plusYears(1)));

        Vehicle saved = vehicleRepository.findById(car.getId()).orElseThrow();
        assertThat(saved.getCustomer().getId()).isEqualTo(buyer.getId());
        assertThat(saved.getRoadTaxExpiry()).isEqualTo(TODAY.plusYears(1));
    }
}
