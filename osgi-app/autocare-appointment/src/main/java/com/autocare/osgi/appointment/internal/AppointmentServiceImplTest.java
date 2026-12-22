package com.autocare.osgi.appointment.internal;

import com.autocare.osgi.appointment.api.Appointment;
import com.autocare.osgi.appointment.api.AppointmentException;
import com.autocare.osgi.appointment.api.AppointmentStatus;
import com.autocare.osgi.appointment.api.ServiceBay;
import com.autocare.osgi.appointment.api.WalkInEntry;
import com.autocare.osgi.appointment.api.WalkInStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppointmentServiceImplTest {

    private AppointmentServiceImpl service;
    private ServiceBay bay1;
    private ServiceBay bay2;

    @BeforeEach
    void setUp() {
        service = new AppointmentServiceImpl();
        bay1 = service.addBay("Bay 1", "General");
        bay2 = service.addBay("Bay 2", "Brakes");
    }

    @Test
    void bookAndCheckAvailability() {
        LocalDate date = LocalDate.now().plusDays(3);
        Appointment booked = service.bookAppointment(
                1L, "Nur Insyirah", 1L, "SAG2113", "Oil Change",
                bay1.id(), "Hafiz Rahman", date, "09:00", "Regular service"
        );

        assertEquals(AppointmentStatus.CONFIRMED, booked.status());
        assertEquals(1, service.getAvailableBays(date, "09:00").size());
        assertEquals(bay2.id(), service.getAvailableBays(date, "09:00").get(0).id());
        assertThrows(AppointmentException.class, () -> service.bookAppointment(
                2L, "Ahmad", 2L, "VKA8821", "Brake Check",
                bay1.id(), "Kevin Tan", date, "09:00", ""
        ));
    }

    @Test
    void rescheduleAndCancelRespect24HourRule() {
        LocalDate futureDate = LocalDate.now().plusDays(4);
        Appointment booked = service.bookAppointment(
                1L, "Nur Insyirah", 1L, "SAG2113", "Oil Change",
                bay1.id(), "Hafiz Rahman", futureDate, "11:00", ""
        );

        Appointment moved = service.rescheduleAppointment(booked.id(), futureDate.plusDays(1), "14:00", bay2.id());
        assertEquals("14:00", moved.timeSlot());
        assertEquals(bay2.id(), moved.bayId());

        Appointment cancelled = service.cancelAppointment(booked.id());
        assertEquals(AppointmentStatus.CANCELLED, cancelled.status());
    }

    @Test
    void walkInQueueFlow() {
        WalkInEntry entry = service.addWalkIn("Ali", "0123456789", "ABC1234", "Tire Patch");
        assertEquals("W-001", entry.queueNumber());
        assertEquals(WalkInStatus.WAITING, entry.status());

        WalkInEntry updated = service.updateWalkInStatus(entry.id(), WalkInStatus.DONE);
        assertEquals(WalkInStatus.DONE, updated.status());
    }

    @Test
    void convertToWorkOrderAndReminders() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        Appointment booked = service.bookAppointment(
                1L, "Nur Insyirah", 1L, "SAG2113", "Oil Change",
                bay1.id(), "Hafiz Rahman", tomorrow, "16:00", ""
        );

        assertEquals(1, service.getUpcomingReminders().size());
        Appointment reminded = service.markReminderSent(booked.id());
        assertTrue(reminded.reminderSent());
        assertTrue(service.getUpcomingReminders().isEmpty());

        Appointment converted = service.convertToWorkOrder(booked.id());
        assertEquals(AppointmentStatus.CONVERTED_TO_WORK_ORDER, converted.status());
        assertNotNull(converted.workOrderId());
    }
}