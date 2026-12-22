package com.autocare.osgi.appointment.api;

import java.time.LocalDate;

public record Appointment(
        long id,
        long customerId,
        String customerName,
        long vehicleId,
        String vehiclePlate,
        String serviceName,
        long bayId,
        String bayName,
        String mechanicName,
        LocalDate appointmentDate,
        String timeSlot,
        String notes,
        AppointmentStatus status,
        Long workOrderId,
        boolean reminderSent
) {}