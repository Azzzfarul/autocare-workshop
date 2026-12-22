package com.autocare.osgi.appointment.internal;

import com.autocare.osgi.appointment.api.Appointment;
import com.autocare.osgi.appointment.api.AppointmentException;
import com.autocare.osgi.appointment.api.AppointmentService;
import com.autocare.osgi.appointment.api.AppointmentStatus;
import com.autocare.osgi.appointment.api.ServiceBay;
import com.autocare.osgi.appointment.api.WalkInEntry;
import com.autocare.osgi.appointment.api.WalkInStatus;
import org.osgi.service.component.annotations.Component;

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

@Component(service = AppointmentService.class)
public class AppointmentServiceImpl implements AppointmentService {

    private static final List<String> ALL_MECHANICS = List.of("Hafiz Rahman", "Kevin Tan", "Daniel Lim");

    private final AtomicLong baySeq = new AtomicLong(1);
    private final AtomicLong appointmentSeq = new AtomicLong(1);
    private final AtomicLong walkInSeq = new AtomicLong(1);
    private final AtomicLong workOrderSeq = new AtomicLong(1001);

    private final Map<Long, ServiceBay> bays = new ConcurrentHashMap<>();
    private final Map<Long, Appointment> appointments = new ConcurrentHashMap<>();
    private final Map<Long, WalkInEntry> walkIns = new ConcurrentHashMap<>();

    @Override
    public ServiceBay addBay(String name, String bayType) {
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
    public Appointment bookAppointment(long customerId, String customerName,
                                       long vehicleId, String vehiclePlate,
                                       String serviceName, long bayId,
                                       String mechanicName, LocalDate date,
                                       String timeSlot, String notes) {
        ServiceBay bay = requireBay(bayId);

        boolean bayTaken = appointments.values().stream()
                .filter(a -> a.status() != AppointmentStatus.CANCELLED)
                .anyMatch(a -> a.bayId() == bayId && a.appointmentDate().equals(date) && a.timeSlot().equals(timeSlot));
        if (bayTaken) {
            throw new AppointmentException("Service bay " + bay.name() + " is already booked for " + date + " " + timeSlot + ".");
        }

        if (mechanicName != null && !mechanicName.isBlank()) {
            boolean mechTaken = appointments.values().stream()
                    .filter(a -> a.status() != AppointmentStatus.CANCELLED)
                    .anyMatch(a -> mechanicName.equalsIgnoreCase(a.mechanicName())
                            && a.appointmentDate().equals(date) && a.timeSlot().equals(timeSlot));
            if (mechTaken) {
                throw new AppointmentException("Mechanic " + mechanicName + " is already booked for " + date + " " + timeSlot + ".");
            }
        }

        long id = appointmentSeq.getAndIncrement();
        Appointment appt = new Appointment(
                id, customerId, customerName, vehicleId, vehiclePlate,
                serviceName, bay.id(), bay.name(),
                (mechanicName == null || mechanicName.isBlank()) ? "Unassigned" : mechanicName,
                date, timeSlot, notes == null ? "" : notes,
                AppointmentStatus.CONFIRMED, null, false
        );
        appointments.put(id, appt);
        return appt;
    }

    @Override
    public List<ServiceBay> getAvailableBays(LocalDate date, String timeSlot) {
        Set<Long> bookedBayIds = appointments.values().stream()
                .filter(a -> a.status() != AppointmentStatus.CANCELLED)
                .filter(a -> a.appointmentDate().equals(date) && a.timeSlot().equals(timeSlot))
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
        Set<String> bookedMechanics = appointments.values().stream()
                .filter(a -> a.status() != AppointmentStatus.CANCELLED)
                .filter(a -> a.appointmentDate().equals(date) && a.timeSlot().equals(timeSlot))
                .map(Appointment::mechanicName)
                .collect(Collectors.toSet());

        List<String> free = new ArrayList<>();
        for (String m : ALL_MECHANICS) {
            if (!bookedMechanics.contains(m)) {
                free.add(m);
            }
        }
        return free;
    }

    @Override
    public Appointment rescheduleAppointment(long appointmentId, LocalDate newDate, String newTimeSlot, long newBayId) {
        Appointment existing = requireAppointment(appointmentId);
        enforce24HourRule(existing);
        ServiceBay newBay = requireBay(newBayId);

        boolean slotTaken = appointments.values().stream()
                .filter(a -> a.id() != appointmentId && a.status() != AppointmentStatus.CANCELLED)
                .anyMatch(a -> a.bayId() == newBayId && a.appointmentDate().equals(newDate) && a.timeSlot().equals(newTimeSlot));
        if (slotTaken) {
            throw new AppointmentException("New bay/slot is already occupied.");
        }

        Appointment updated = new Appointment(
                existing.id(), existing.customerId(), existing.customerName(),
                existing.vehicleId(), existing.vehiclePlate(), existing.serviceName(),
                newBay.id(), newBay.name(), existing.mechanicName(),
                newDate, newTimeSlot, existing.notes(),
                existing.status(), existing.workOrderId(), existing.reminderSent()
        );
        appointments.put(appointmentId, updated);
        return updated;
    }

    @Override
    public Appointment cancelAppointment(long appointmentId) {
        Appointment existing = requireAppointment(appointmentId);
        enforce24HourRule(existing);

        Appointment cancelled = new Appointment(
                existing.id(), existing.customerId(), existing.customerName(),
                existing.vehicleId(), existing.vehiclePlate(), existing.serviceName(),
                existing.bayId(), existing.bayName(), existing.mechanicName(),
                existing.appointmentDate(), existing.timeSlot(), existing.notes(),
                AppointmentStatus.CANCELLED, existing.workOrderId(), existing.reminderSent()
        );
        appointments.put(appointmentId, cancelled);
        return cancelled;
    }

    @Override
    public WalkInEntry addWalkIn(String customerName, String phone, String vehiclePlate, String serviceName) {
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
    public WalkInEntry updateWalkInStatus(long walkInId, WalkInStatus status) {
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
    public Appointment convertToWorkOrder(long appointmentId) {
        Appointment existing = requireAppointment(appointmentId);
        if (existing.status() == AppointmentStatus.CANCELLED) {
            throw new AppointmentException("Cannot convert a cancelled appointment to a work order.");
        }
        if (existing.status() == AppointmentStatus.CONVERTED_TO_WORK_ORDER) {
            throw new AppointmentException("Appointment is already converted to WO #" + existing.workOrderId() + ".");
        }

        long woId = workOrderSeq.getAndIncrement();
        Appointment converted = new Appointment(
                existing.id(), existing.customerId(), existing.customerName(),
                existing.vehicleId(), existing.vehiclePlate(), existing.serviceName(),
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
    public Appointment markReminderSent(long appointmentId) {
        Appointment existing = requireAppointment(appointmentId);
        Appointment updated = new Appointment(
                existing.id(), existing.customerId(), existing.customerName(),
                existing.vehicleId(), existing.vehiclePlate(), existing.serviceName(),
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

    private void enforce24HourRule(Appointment appt) {
        LocalTime slotTime = LocalTime.parse(appt.timeSlot());
        LocalDateTime scheduled = LocalDateTime.of(appt.appointmentDate(), slotTime);
        if (LocalDateTime.now().isAfter(scheduled.minusHours(24))) {
            throw new AppointmentException("Changes or cancellations must be made at least 24 hours before the appointment.");
        }
    }
}