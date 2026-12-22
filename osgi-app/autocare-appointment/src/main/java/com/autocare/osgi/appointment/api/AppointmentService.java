package com.autocare.osgi.appointment.api;

import java.time.LocalDate;
import java.util.List;

public interface AppointmentService {

    // Seed / lookup
    ServiceBay addBay(String name, String bayType);
    List<ServiceBay> listBays();
    List<Appointment> listAppointments();

    // Use Case 1: Book a service appointment
    Appointment bookAppointment(long customerId, String customerName,
                                long vehicleId, String vehiclePlate,
                                String serviceName, long bayId,
                                String mechanicName, LocalDate date,
                                String timeSlot, String notes);

    // Use Case 2: Check bay and mechanic availability
    List<ServiceBay> getAvailableBays(LocalDate date, String timeSlot);
    List<String> getAvailableMechanics(LocalDate date, String timeSlot);

    // Use Case 3: Reschedule or cancel (at least 24 hours before)
    Appointment rescheduleAppointment(long appointmentId, LocalDate newDate, String newTimeSlot, long newBayId);
    Appointment cancelAppointment(long appointmentId);

    // Use Case 4: Walk-in queue
    WalkInEntry addWalkIn(String customerName, String phone, String vehiclePlate, String serviceName);
    WalkInEntry updateWalkInStatus(long walkInId, WalkInStatus status);
    List<WalkInEntry> listWalkIns();

    // Use Case 5: Convert appointment into a work order
    Appointment convertToWorkOrder(long appointmentId);

    // Use Case 6: Appointment reminders (within next 48 hours)
    List<Appointment> getUpcomingReminders();
    Appointment markReminderSent(long appointmentId);
}