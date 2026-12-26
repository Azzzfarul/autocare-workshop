
package rs.milutinovic.carservice.appointment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerRepository;
import rs.milutinovic.carservice.mechanic.Mechanic;
import rs.milutinovic.carservice.mechanic.MechanicRepository;
import rs.milutinovic.carservice.servicecatalog.ServiceType;
import rs.milutinovic.carservice.servicecatalog.ServiceTypeRepository;
import rs.milutinovic.carservice.vehicle.Vehicle;
import rs.milutinovic.carservice.vehicle.VehicleRepository;
import rs.milutinovic.carservice.workorder.WorkOrder;
import rs.milutinovic.carservice.workorder.WorkOrderRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@WithMockUser(roles = "ADMIN")
class AppointmentFlowIntegrationTest {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private ServiceBayRepository bayRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private ServiceTypeRepository serviceTypeRepository;

    @Autowired
    private MechanicRepository mechanicRepository;

    @Autowired
    private WorkOrderRepository workOrderRepository;

    private final String tag = UUID.randomUUID()
            .toString().replace("-", "").substring(0, 10);

    // Create unique customer and vehicle test data
    private Vehicle createVehicle() {

        Customer customer = customerRepository.save(
                Customer.builder()
                        .firstName("Appointment")
                        .lastName("Test")
                        .email("appointment-" + tag + "-"
                                + UUID.randomUUID() + "@example.com")
                        .phone("012-3456789")
                        .build()
        );

        return vehicleRepository.save(
                Vehicle.builder()
                        .customer(customer)
                        .make("Perodua")
                        .model("Myvi")
                        .year(2022)
                        .vin("T" + UUID.randomUUID()
                                .toString().replace("-", "").substring(0, 16))
                        .licensePlate("T" + UUID.randomUUID()
                                .toString().replace("-", "").substring(0, 8))
                        .build()
        );
    }

    private ServiceType serviceType() {
        return serviceTypeRepository.findAll()
                .stream()
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError("No service type was seeded for the test"));
    }

    private ServiceBay bay(int index) {
        return bayRepository.findByActiveTrue()
                .stream()
                .skip(index)
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError("Not enough active service bays for the test"));
    }

    private Mechanic mechanic() {
        return mechanicRepository.findAll()
                .stream()
                .filter(Mechanic::isActive)
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError("No active mechanic was seeded for the test"));
    }

    // Reusable appointment creation method
    private Appointment book(
            LocalDate date,
            String slot,
            ServiceBay bay,
            Mechanic mechanic) {

        Vehicle vehicle = createVehicle();

        return appointmentService.bookAppointment(
                vehicle.getCustomer().getId(),
                vehicle.getId(),
                serviceType().getId(),
                bay.getId(),
                mechanic == null ? null : mechanic.getId(),
                date,
                slot,
                "Integration test appointment"
        );
    }

    // TEST 1: Reject double booking of the same service bay
    @Test
    void booking_rejectsDoubleBookingOfTheSameBay() {

        LocalDate date = LocalDate.now().plusDays(10);

        ServiceBay bay = bay(0);

        book(date, "09:00", bay, null);

        assertThatThrownBy(() ->
                book(date, "09:00", bay, null)
        )
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("service bay is already booked");
    }

    // TEST 2: Reject double booking of the same mechanic
    @Test
    void booking_rejectsDoubleBookingOfTheSameMechanic() {

        LocalDate date = LocalDate.now().plusDays(11);

        Mechanic mechanic = mechanic();

        book(date, "10:00", bay(0), mechanic);

        assertThatThrownBy(() ->
                book(date, "10:00", bay(1), mechanic)
        )
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("mechanic is already booked");
    }

    // TEST 3: Reject rescheduling less than 24 hours before appointment
    @Test
    void reschedule_isRejectedWhenAppointmentIsLessThan24HoursAway() {

        LocalDateTime soon = LocalDateTime.now().plusHours(12);

        Appointment appointment = book(
                soon.toLocalDate(),
                soon.toLocalTime().format(
                        DateTimeFormatter.ofPattern("HH:mm")),
                bay(0),
                null
        );

        assertThatThrownBy(() ->
                appointmentService.rescheduleAppointment(
                        appointment.getId(),
                        LocalDate.now().plusDays(5),
                        "11:00",
                        bay(1).getId()
                )
        )
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("at least 24 hours before");
    }

    // TEST 4: Reject cancellation less than 24 hours before appointment
    @Test
    void cancel_isRejectedWhenAppointmentIsLessThan24HoursAway() {

        LocalDateTime soon = LocalDateTime.now().plusHours(12);

        Appointment appointment = book(
                soon.toLocalDate(),
                soon.toLocalTime().format(
                        DateTimeFormatter.ofPattern("HH:mm")),
                bay(0),
                null
        );

        assertThatThrownBy(() ->
                appointmentService.cancelAppointment(appointment.getId())
        )
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("at least 24 hours before");
    }

    // TEST 5: Convert an appointment into a work order
    @Test
    void convertToWorkOrder_createsWorkOrderAndLinksItToAppointment() {

        Vehicle vehicle = createVehicle();

        ServiceType service = serviceType();

        Mechanic mechanic = mechanic();

        Appointment appointment = appointmentService.bookAppointment(
                vehicle.getCustomer().getId(),
                vehicle.getId(),
                service.getId(),
                bay(0).getId(),
                mechanic.getId(),
                LocalDate.now().plusDays(12),
                "14:00",
                "Customer reports engine noise"
        );

        Long workOrderId =
                appointmentService.convertToWorkOrder(appointment.getId());

        Appointment updatedAppointment =
                appointmentRepository.findById(appointment.getId())
                        .orElseThrow();

        WorkOrder workOrder =
                workOrderRepository.findById(workOrderId)
                        .orElseThrow();

        assertThat(updatedAppointment.getStatus())
                .isEqualTo(AppointmentStatus.CONVERTED_TO_WORK_ORDER);

        assertThat(updatedAppointment.getWorkOrderId())
                .isEqualTo(workOrderId);

        assertThat(workOrder.getVehicle().getId())
                .isEqualTo(vehicle.getId());

        assertThat(workOrder.getNotes())
                .isEqualTo("Customer reports engine noise");

        assertThat(workOrder.getMechanic().getId())
                .isEqualTo(mechanic.getId());

        assertThat(workOrder.getItems()).hasSize(1);

        assertThat(workOrder.getItems().get(0).getServiceType().getId())
                .isEqualTo(service.getId());

        assertThat(workOrder.getItems().get(0).getQuantity())
                .isEqualTo(1);
    }
}
