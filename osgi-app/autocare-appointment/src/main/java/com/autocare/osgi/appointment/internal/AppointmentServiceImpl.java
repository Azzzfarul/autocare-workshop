package com.autocare.osgi.appointment.internal;

import com.autocare.osgi.appointment.api.Appointment;
import com.autocare.osgi.appointment.api.AppointmentException;
import com.autocare.osgi.appointment.api.AppointmentService;
import com.autocare.osgi.appointment.api.AppointmentStatus;
import com.autocare.osgi.appointment.api.ServiceBay;
import com.autocare.osgi.appointment.api.WalkInEntry;
import com.autocare.osgi.appointment.api.WalkInStatus;
import com.autocare.osgi.customer.api.Customer;
import com.autocare.osgi.customer.api.CustomerException;
import com.autocare.osgi.customer.api.CustomerService;
import com.autocare.osgi.customer.api.Vehicle;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Component(service = AppointmentService.class, immediate = true)
public class AppointmentServiceImpl implements AppointmentService {

    static final List<String> VALID_TIME_SLOTS = List.of("09:00", "11:00", "14:00", "16:00");
    private static final List<String> ALL_MECHANICS = List.of("Hafiz Rahman", "Kevin Tan", "Daniel Lim");

    @Reference
    CustomerService customers;

    private final AtomicLong baySeq = new AtomicLong(1);
    private final AtomicLong appointmentSeq = new AtomicLong(1);
    private final AtomicLong walkInSeq = new AtomicLong(1);
    @Reference(cardinality=org.osgi.service.component.annotations.ReferenceCardinality.OPTIONAL,
        policy=org.osgi.service.component.annotations.ReferencePolicy.DYNAMIC)
    volatile com.autocare.osgi.appointment.api.WorkOrderCreation workOrders;

    private final Map<Long, ServiceBay> bays = new ConcurrentHashMap<>();
    private final Map<Long, Appointment> appointments = new ConcurrentHashMap<>();
    private final Map<Long, WalkInEntry> walkIns = new ConcurrentHashMap<>();

    @Activate
    void activate() {
        DemoData.load(this);
    }

    @Override
    public synchronized ServiceBay addBay(String name, String bayType) {
        long id = baySeq.getAndIncrement();
        ServiceBay bay = new ServiceBay(id, name, bayType, true);
        bays.put(id, bay);
        return bay;
    }

    @Override
    public List<ServiceBay> listBays() {
        return bays.values().stream()
                .sorted(Comparator.comparingLong(ServiceBay::id))
                .toList();
    }

    @Override
    public List<Appointment> listAppointments() {
        return appointments.values().stream()
                .sorted(Comparator.comparing(Appointment::appointmentDate)
                        .thenComparing(Appointment::timeSlot))
                .toList();
    }

    @Override
    public synchronized Appointment bookAppointment(String vehiclePlate,
                                                    String serviceName, long bayId,
                                                    String mechanicName, LocalDate date,
                                                    String timeSlot, String notes) {
        if (vehiclePlate == null || vehiclePlate.isBlank()) {
            throw new AppointmentException("Vehicle plate is required.");
        }
        if (serviceName == null || serviceName.isBlank()) {
            throw new AppointmentException("Service name is required.");
        }

        String slot = validateFutureSlot(date, timeSlot);
        ServiceBay bay = requireBay(bayId);

        Vehicle vehicle;
        Customer customer;
        try {
            vehicle = customers.getVehicle(vehiclePlate);
            customer = customers.getCustomer(vehicle.ownerId());
        } catch (CustomerException e) {
            throw new AppointmentException(e.getMessage());
        }

        ensureBayFree(bayId, date, slot, -1L);

        String mechanic = (mechanicName == null || mechanicName.isBlank()) ? "Unassigned" : mechanicName.strip();
        ensureMechanicFree(mechanic, date, slot, -1L);

        long id = appointmentSeq.getAndIncrement();
        Appointment appt = new Appointment(
                id, customer.id(), customer.fullName(), vehicle.plate(),
                serviceName.strip(), bay.id(), bay.name(), mechanic,
                date, slot, notes == null ? "" : notes.strip(),
                AppointmentStatus.CONFIRMED, null, false
        );
        appointments.put(id, appt);
        return appt;
    }

    @Override
    public List<ServiceBay> getAvailableBays(LocalDate date, String timeSlot) {
        if (date == null) {
            throw new AppointmentException("Date is required.");
        }
        String slot = validateSlot(timeSlot);

        Set<Long> bookedBayIds = appointments.values().stream()
                .filter(a -> a.status() != AppointmentStatus.CANCELLED)
                .filter(a -> a.appointmentDate().equals(date) && a.timeSlot().equals(slot))
                .map(Appointment::bayId)
                .collect(Collectors.toSet());

        return bays.values().stream()
                .filter(ServiceBay::active)
                .filter(b -> !bookedBayIds.contains(b.id()))
                .sorted(Comparator.comparingLong(ServiceBay::id))
                .toList();
    }

    @Override
    public List<String> getAvailableMechanics(LocalDate date, String timeSlot) {
        if (date == null) {
            throw new AppointmentException("Date is required.");
        }
        String slot = validateSlot(timeSlot);

        Set<String> bookedMechanics = appointments.values().stream()
                .filter(a -> a.status() != AppointmentStatus.CANCELLED)
                .filter(a -> a.appointmentDate().equals(date) && a.timeSlot().equals(slot))
                .map(a -> a.mechanicName().toLowerCase())
                .collect(Collectors.toSet());

        List<String> free = new ArrayList<>();
        for (String m : ALL_MECHANICS) {
            if (!bookedMechanics.contains(m.toLowerCase())) {
                free.add(m);
            }
        }
        return free;
    }

    @Override
    public synchronized Appointment rescheduleAppointment(long appointmentId, LocalDate newDate,
                                                          String newTimeSlot, long newBayId) {
        Appointment existing = requireAppointment(appointmentId);
        requireConfirmed(existing, "rescheduled");
        enforce24HourRule(existing);

        String slot = validateFutureSlot(newDate, newTimeSlot);
        ServiceBay newBay = requireBay(newBayId);

        ensureBayFree(newBayId, newDate, slot, appointmentId);
        ensureMechanicFree(existing.mechanicName(), newDate, slot, appointmentId);

        Appointment updated = new Appointment(
                existing.id(), existing.customerId(), existing.customerName(),
                existing.vehiclePlate(), existing.serviceName(),
                newBay.id(), newBay.name(), existing.mechanicName(),
                newDate, slot, existing.notes(),
                existing.status(), existing.workOrderId(), false
        );
        appointments.put(appointmentId, updated);
        return updated;
    }

    @Override
    public synchronized Appointment cancelAppointment(long appointmentId) {
        Appointment existing = requireAppointment(appointmentId);
        requireConfirmed(existing, "cancelled");
        enforce24HourRule(existing);

        Appointment cancelled = new Appointment(
                existing.id(), existing.customerId(), existing.customerName(),
                existing.vehiclePlate(), existing.serviceName(),
                existing.bayId(), existing.bayName(), existing.mechanicName(),
                existing.appointmentDate(), existing.timeSlot(), existing.notes(),
                AppointmentStatus.CANCELLED, existing.workOrderId(), existing.reminderSent()
        );
        appointments.put(appointmentId, cancelled);
        return cancelled;
    }

    @Override
    public synchronized WalkInEntry addWalkIn(String customerName, String phone, String vehiclePlate, String serviceName) {
        long id = walkInSeq.getAndIncrement();
        String queueNo = String.format("W-%03d", id);
        WalkInEntry entry = new WalkInEntry(
                id, queueNo, customerName, phone, vehiclePlate, serviceName,
                WalkInStatus.WAITING, LocalDateTime.now()
        );
        walkIns.put(id, entry);
        return entry;
    }

    @Override
    public synchronized WalkInEntry updateWalkInStatus(long walkInId, WalkInStatus status) {
        WalkInEntry existing = walkIns.get(walkInId);
        if (existing == null) {
            throw new AppointmentException("Walk-in entry not found: " + walkInId);
        }
        WalkInEntry updated = new WalkInEntry(
                existing.id(), existing.queueNumber(), existing.customerName(),
                existing.phone(), existing.vehiclePlate(), existing.serviceName(),
                status, existing.checkInTime()
        );
        walkIns.put(walkInId, updated);
        return updated;
    }

    @Override
    public List<WalkInEntry> listWalkIns() {
        return walkIns.values().stream()
                .sorted(Comparator.comparingLong(WalkInEntry::id))
                .toList();
    }

    @Override
    public synchronized Appointment convertToWorkOrder(long appointmentId) {
        Appointment existing = requireAppointment(appointmentId);
        if (existing.status() == AppointmentStatus.CANCELLED) {
            throw new AppointmentException("Cannot convert a cancelled appointment to a work order.");
        }
        if (existing.status() == AppointmentStatus.CONVERTED_TO_WORK_ORDER) {
            throw new AppointmentException("Appointment is already converted to WO #" + existing.workOrderId() + ".");
        }

        var creator = workOrders;
        if (creator == null) throw new AppointmentException("Work order module is unavailable; appointment was not converted.");
        long woId = creator.create(existing.vehiclePlate(), existing.serviceName(), existing.notes());
        Appointment converted = new Appointment(
                existing.id(), existing.customerId(), existing.customerName(),
                existing.vehiclePlate(), existing.serviceName(),
                existing.bayId(), existing.bayName(), existing.mechanicName(),
                existing.appointmentDate(), existing.timeSlot(), existing.notes(),
                AppointmentStatus.CONVERTED_TO_WORK_ORDER, woId, existing.reminderSent()
        );
        appointments.put(appointmentId, converted);
        return converted;
    }

    @Override
    public List<Appointment> getUpcomingReminders() {
        LocalDate today = LocalDate.now();
        LocalDate inTwoDays = today.plusDays(2);
        return appointments.values().stream()
                .filter(a -> a.status() != AppointmentStatus.CANCELLED)
                .filter(a -> !a.reminderSent())
                .filter(a -> !a.appointmentDate().isBefore(today) && !a.appointmentDate().isAfter(inTwoDays))
                .sorted(Comparator.comparing(Appointment::appointmentDate).thenComparing(Appointment::timeSlot))
                .toList();
    }

    @Override
    public synchronized Appointment markReminderSent(long appointmentId) {
        Appointment existing = requireAppointment(appointmentId);
        Appointment updated = new Appointment(
                existing.id(), existing.customerId(), existing.customerName(),
                existing.vehiclePlate(), existing.serviceName(),
                existing.bayId(), existing.bayName(), existing.mechanicName(),
                existing.appointmentDate(), existing.timeSlot(), existing.notes(),
                existing.status(), existing.workOrderId(), true
        );
        appointments.put(appointmentId, updated);
        return updated;
    }

    private ServiceBay requireBay(long bayId) {
        ServiceBay bay = bays.get(bayId);
        if (bay == null) {
            throw new AppointmentException("Service bay not found: " + bayId);
        }
        return bay;
    }

    private Appointment requireAppointment(long id) {
        Appointment appt = appointments.get(id);
        if (appt == null) {
            throw new AppointmentException("Appointment not found: " + id);
        }
        return appt;
    }

    private static void requireConfirmed(Appointment appt, String action) {
        if (appt.status() != AppointmentStatus.CONFIRMED) {
            throw new AppointmentException("Only CONFIRMED appointments can be " + action
                    + " (current status: " + appt.status() + ").");
        }
    }

    private static String validateSlot(String timeSlot) {
        if (timeSlot == null || timeSlot.isBlank()) {
            throw new AppointmentException("Time slot is required. Allowed slots: "
                    + String.join(", ", VALID_TIME_SLOTS) + ".");
        }
        String slot = timeSlot.strip();
        if (!VALID_TIME_SLOTS.contains(slot)) {
            throw new AppointmentException("Invalid time slot '" + slot + "'. Allowed slots: "
                    + String.join(", ", VALID_TIME_SLOTS) + ".");
        }
        return slot;
    }

    private static String validateFutureSlot(LocalDate date, String timeSlot) {
        if (date == null) {
            throw new AppointmentException("Appointment date is required.");
        }
        String slot = validateSlot(timeSlot);
        if (date.isBefore(LocalDate.now())) {
            throw new AppointmentException("Appointment date cannot be in the past.");
        }
        if (LocalDateTime.of(date, LocalTime.parse(slot)).isBefore(LocalDateTime.now())) {
            throw new AppointmentException("Appointment date and time cannot be in the past.");
        }
        return slot;
    }

    private void ensureBayFree(long bayId, LocalDate date, String slot, long excludeId) {
        ServiceBay bay = requireBay(bayId);
        boolean taken = appointments.values().stream()
                .filter(a -> a.id() != excludeId && a.status() != AppointmentStatus.CANCELLED)
                .anyMatch(a -> a.bayId() == bayId && a.appointmentDate().equals(date) && a.timeSlot().equals(slot));
        if (taken) {
            throw new AppointmentException("Service bay " + bay.name() + " is already booked for " + date + " " + slot + ".");
        }
    }

    private void ensureMechanicFree(String mechanicName, LocalDate date, String slot, long excludeId) {
        if (mechanicName == null || mechanicName.isBlank() || "Unassigned".equalsIgnoreCase(mechanicName)) {
            return;
        }
        boolean taken = appointments.values().stream()
                .filter(a -> a.id() != excludeId && a.status() != AppointmentStatus.CANCELLED)
                .anyMatch(a -> mechanicName.equalsIgnoreCase(a.mechanicName())
                        && a.appointmentDate().equals(date) && a.timeSlot().equals(slot));
        if (taken) {
            throw new AppointmentException("Mechanic " + mechanicName + " is already booked for " + date + " " + slot + ".");
        }
    }

    private static void enforce24HourRule(Appointment appt) {
        LocalTime slotTime = LocalTime.parse(appt.timeSlot());
        LocalDateTime scheduled = LocalDateTime.of(appt.appointmentDate(), slotTime);
        if (LocalDateTime.now().isAfter(scheduled.minusHours(24))) {
            throw new AppointmentException("Changes or cancellations must be made at least 24 hours before the appointment.");
        }
    }
}