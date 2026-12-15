package rs.milutinovic.carservice.appointment;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.common.exception.ResourceNotFoundException;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerRepository;
import rs.milutinovic.carservice.mechanic.Mechanic;
import rs.milutinovic.carservice.mechanic.MechanicRepository;
import rs.milutinovic.carservice.servicecatalog.ServiceType;
import rs.milutinovic.carservice.servicecatalog.ServiceTypeRepository;
import rs.milutinovic.carservice.vehicle.Vehicle;
import rs.milutinovic.carservice.vehicle.VehicleRepository;
import rs.milutinovic.carservice.workorder.WorkOrder;
import rs.milutinovic.carservice.workorder.WorkOrderService;
import rs.milutinovic.carservice.workorder.dto.AddItemRequest;
import rs.milutinovic.carservice.workorder.dto.CreateWorkOrderRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final ServiceBayRepository bayRepository;
    private final WalkInRepository walkInRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceTypeRepository serviceTypeRepository;
    private final MechanicRepository mechanicRepository;
    private final WorkOrderService workOrderService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              ServiceBayRepository bayRepository,
                              WalkInRepository walkInRepository,
                              CustomerRepository customerRepository,
                              VehicleRepository vehicleRepository,
                              ServiceTypeRepository serviceTypeRepository,
                              MechanicRepository mechanicRepository,
                              WorkOrderService workOrderService) {
        this.appointmentRepository = appointmentRepository;
        this.bayRepository = bayRepository;
        this.walkInRepository = walkInRepository;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceTypeRepository = serviceTypeRepository;
        this.mechanicRepository = mechanicRepository;
        this.workOrderService = workOrderService;
    }

    public List<Appointment> getAllAppointments() {
        return appointmentRepository.findAllByOrderByAppointmentDateAscTimeSlotAsc();
    }

    public List<ServiceBay> getAllActiveBays() {
        return bayRepository.findByActiveTrue();
    }

    // USE CASE 2: Check bay and mechanic availability
    public List<ServiceBay> getAvailableBays(LocalDate date, String timeSlot) {
        List<Appointment> existing = appointmentRepository
                .findByAppointmentDateAndStatusNot(date, AppointmentStatus.CANCELLED);
        Set<Long> bookedBayIds = existing.stream()
                .filter(a -> a.getTimeSlot().equals(timeSlot))
                .map(a -> a.getBay().getId())
                .collect(Collectors.toSet());

        return bayRepository.findByActiveTrue().stream()
                .filter(bay -> !bookedBayIds.contains(bay.getId()))
                .toList();
    }

    public List<Mechanic> getAvailableMechanics(LocalDate date, String timeSlot) {
        List<Appointment> existing = appointmentRepository
                .findByAppointmentDateAndStatusNot(date, AppointmentStatus.CANCELLED);
        Set<Long> bookedMechanicIds = existing.stream()
                .filter(a -> a.getTimeSlot().equals(timeSlot) && a.getMechanic() != null)
                .map(a -> a.getMechanic().getId())
                .collect(Collectors.toSet());

        return mechanicRepository.findAll().stream()
                .filter(Mechanic::isActive)
                .filter(m -> !bookedMechanicIds.contains(m.getId()))
                .toList();
    }

    // USE CASE 1: Book a service appointment
    public Appointment bookAppointment(Long customerId, Long vehicleId, Long serviceTypeId,
                                       Long bayId, Long mechanicId, LocalDate date,
                                       String timeSlot, String notes) {
        if (appointmentRepository.existsByBayIdAndAppointmentDateAndTimeSlotAndStatusNot(
                bayId, date, timeSlot, AppointmentStatus.CANCELLED)) {
            throw new InvalidStateException("Selected service bay is already booked for this slot.");
        }
        if (mechanicId != null && appointmentRepository.existsByMechanicIdAndAppointmentDateAndTimeSlotAndStatusNot(
                mechanicId, date, timeSlot, AppointmentStatus.CANCELLED)) {
            throw new InvalidStateException("Selected mechanic is already booked for this slot.");
        }

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
        ServiceType serviceType = serviceTypeRepository.findById(serviceTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("Service type not found"));
        ServiceBay bay = bayRepository.findById(bayId)
                .orElseThrow(() -> new ResourceNotFoundException("Service bay not found"));

        Appointment appt = new Appointment();
        appt.setCustomer(customer);
        appt.setVehicle(vehicle);
        appt.setServiceType(serviceType);
        appt.setBay(bay);
        if (mechanicId != null) {
            Mechanic mechanic = mechanicRepository.findById(mechanicId)
                    .orElseThrow(() -> new ResourceNotFoundException("Mechanic not found"));
            appt.setMechanic(mechanic);
        }
        appt.setAppointmentDate(date);
        appt.setTimeSlot(timeSlot);
        appt.setNotes(notes);
        appt.setStatus(AppointmentStatus.CONFIRMED);

        return appointmentRepository.save(appt);
    }

    // USE CASE 3: Reschedule or cancel (at least 24 hours before)
    public Appointment rescheduleAppointment(Long appointmentId, LocalDate newDate, String newTimeSlot, Long newBayId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        enforce24HourRule(appt);

        if (appointmentRepository.existsByBayIdAndAppointmentDateAndTimeSlotAndStatusNot(
                newBayId, newDate, newTimeSlot, AppointmentStatus.CANCELLED)) {
            throw new InvalidStateException("New bay/time slot is already occupied.");
        }

        ServiceBay newBay = bayRepository.findById(newBayId)
                .orElseThrow(() -> new ResourceNotFoundException("Service bay not found"));

        appt.setAppointmentDate(newDate);
        appt.setTimeSlot(newTimeSlot);
        appt.setBay(newBay);
        return appointmentRepository.save(appt);
    }

    public Appointment cancelAppointment(Long appointmentId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        enforce24HourRule(appt);
        appt.setStatus(AppointmentStatus.CANCELLED);
        return appointmentRepository.save(appt);
    }

    private void enforce24HourRule(Appointment appt) {
        LocalTime slotTime = LocalTime.parse(appt.getTimeSlot());
        LocalDateTime scheduledDateTime = LocalDateTime.of(appt.getAppointmentDate(), slotTime);
        if (LocalDateTime.now().isAfter(scheduledDateTime.minusHours(24))) {
            throw new InvalidStateException("Changes or cancellations must be made at least 24 hours before the appointment.");
        }
    }

    // USE CASE 4: Walk-in queue
    public List<WalkInEntry> getWalkInQueue() {
        return walkInRepository.findAllByOrderByCheckInTimeAsc();
    }

    public WalkInEntry addWalkIn(String customerName, String phone, String vehiclePlate, Long serviceTypeId) {
        ServiceType serviceType = serviceTypeRepository.findById(serviceTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("Service type not found"));

        long count = walkInRepository.count() + 1;
        WalkInEntry entry = new WalkInEntry();
        entry.setQueueNumber(String.format("W-%03d", count));
        entry.setCustomerName(customerName);
        entry.setPhone(phone);
        entry.setVehiclePlate(vehiclePlate);
        entry.setServiceType(serviceType);
        entry.setStatus(WalkInStatus.WAITING);
        return walkInRepository.save(entry);
    }

    public WalkInEntry updateWalkInStatus(Long id, WalkInStatus status) {
        WalkInEntry entry = walkInRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Walk-in entry not found"));
        entry.setStatus(status);
        return walkInRepository.save(entry);
    }

    // USE CASE 5: Convert appointment to work order
    public Long convertToWorkOrder(Long appointmentId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (appt.getStatus() == AppointmentStatus.CONVERTED_TO_WORK_ORDER) {
            throw new InvalidStateException("Appointment is already converted to a work order.");
        }
        if (appt.getStatus() == AppointmentStatus.CANCELLED) {
            throw new InvalidStateException("Cannot convert a cancelled appointment.");
        }

        WorkOrder createdOrder = workOrderService.create(
                new CreateWorkOrderRequest(appt.getVehicle().getId(), appt.getNotes()));

        workOrderService.addItem(createdOrder.getId(),
                new AddItemRequest(appt.getServiceType().getId(), 1));

        if (appt.getMechanic() != null) {
            workOrderService.assignMechanic(createdOrder.getId(), appt.getMechanic().getId());
        }

        appt.setStatus(AppointmentStatus.CONVERTED_TO_WORK_ORDER);
        appt.setWorkOrderId(createdOrder.getId());
        appointmentRepository.save(appt);

        return createdOrder.getId();
    }

    // USE CASE 6: Appointment reminders
    public List<Appointment> getUpcomingReminders() {
        LocalDate today = LocalDate.now();
        return appointmentRepository.findByAppointmentDateBetweenAndReminderSentFalseAndStatusNot(
                today, today.plusDays(2), AppointmentStatus.CANCELLED);
    }

    public void markReminderSent(Long appointmentId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        appt.setReminderSent(true);
        appointmentRepository.save(appt);
    }
}