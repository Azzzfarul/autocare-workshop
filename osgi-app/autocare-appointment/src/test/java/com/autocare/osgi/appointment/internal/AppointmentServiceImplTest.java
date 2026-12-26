package com.autocare.osgi.appointment.internal;

import com.autocare.osgi.appointment.api.Appointment;
import com.autocare.osgi.appointment.api.AppointmentException;
import com.autocare.osgi.appointment.api.AppointmentStatus;
import com.autocare.osgi.appointment.api.ServiceBay;
import com.autocare.osgi.appointment.api.WalkInEntry;
import com.autocare.osgi.appointment.api.WalkInStatus;
import com.autocare.osgi.customer.api.Customer;
import com.autocare.osgi.customer.api.CustomerException;
import com.autocare.osgi.customer.api.CustomerService;
import com.autocare.osgi.customer.api.Vehicle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        service.customers = stubCustomerService();
        service.workOrders = (plate, name, notes) -> 1001L;
        bay1 = service.addBay("Bay 1", "General");
        bay2 = service.addBay("Bay 2", "Brakes");
    }

    @Test
    void bookAndCheckAvailability() {
        LocalDate date = LocalDate.now().plusDays(3);
        Appointment booked = service.bookAppointment(
                "sag2113", "Oil Change", bay1.id(), "Hafiz Rahman", date, "09:00", "Regular service"
        );

        assertEquals(AppointmentStatus.CONFIRMED, booked.status());
        assertEquals("Nur Insyirah", booked.customerName());
        assertEquals("SAG2113", booked.vehiclePlate());
        assertEquals(1, service.getAvailableBays(date, "09:00").size());
        assertEquals(bay2.id(), service.getAvailableBays(date, "09:00").get(0).id());

        assertThrows(AppointmentException.class, () -> service.bookAppointment(
                "VKA8821", "Brake Check", bay1.id(), "Kevin Tan", date, "09:00", ""
        ));
        assertThrows(AppointmentException.class, () -> service.bookAppointment(
                "ZZZ9999", "Oil Change", bay2.id(), "Kevin Tan", date, "09:00", ""
        ));
    }

    @Test
    void rejectsInvalidTimeSlotAndPastDate() {
        LocalDate futureDate = LocalDate.now().plusDays(4);
        LocalDate yesterday = LocalDate.now().minusDays(1);

        assertThrows(AppointmentException.class, () -> service.bookAppointment(
                "SAG2113", "Oil Change", bay1.id(), "Hafiz Rahman", futureDate, "9am", ""
        ));
        assertThrows(AppointmentException.class, () -> service.bookAppointment(
                "SAG2113", "Oil Change", bay1.id(), "Hafiz Rahman", futureDate, "25:00", ""
        ));
        assertThrows(AppointmentException.class, () -> service.bookAppointment(
                "SAG2113", "Oil Change", bay1.id(), "Hafiz Rahman", yesterday, "09:00", ""
        ));

        Appointment booked = service.bookAppointment(
                "SAG2113", "Oil Change", bay1.id(), "Hafiz Rahman", futureDate, "09:00", ""
        );
        assertThrows(AppointmentException.class, () -> service.rescheduleAppointment(
                booked.id(), futureDate, "9am", bay2.id()
        ));
        assertThrows(AppointmentException.class, () -> service.rescheduleAppointment(
                booked.id(), yesterday, "09:00", bay2.id()
        ));
    }

    @Test
    void rescheduleAndCancelRespect24HourRule() {
        LocalDate futureDate = LocalDate.now().plusDays(4);
        Appointment booked = service.bookAppointment(
                "SAG2113", "Oil Change", bay1.id(), "Hafiz Rahman", futureDate, "11:00", ""
        );
        service.markReminderSent(booked.id());

        Appointment moved = service.rescheduleAppointment(booked.id(), futureDate.plusDays(1), "14:00", bay2.id());
        assertEquals("14:00", moved.timeSlot());
        assertEquals(bay2.id(), moved.bayId());
        assertFalse(moved.reminderSent());

        Appointment cancelled = service.cancelAppointment(booked.id());
        assertEquals(AppointmentStatus.CANCELLED, cancelled.status());
    }

    @Test
    void cannotRescheduleOrCancelWithin24Hours() {
        LocalDateTime soon = nextSlotWithin24Hours();
        Appointment booked = service.bookAppointment(
                "SAG2113", "Oil Change", bay1.id(), "Hafiz Rahman",
                soon.toLocalDate(), String.format("%02d:%02d", soon.getHour(), soon.getMinute()), ""
        );

        assertThrows(AppointmentException.class, () -> service.cancelAppointment(booked.id()));
        assertThrows(AppointmentException.class, () -> service.rescheduleAppointment(
                booked.id(), LocalDate.now().plusDays(4), "14:00", bay2.id()
        ));
    }

    @Test
    void rescheduleChecksMechanicAvailability() {
        LocalDate futureDate = LocalDate.now().plusDays(4);
        service.bookAppointment("SAG2113", "Oil Change", bay1.id(), "Hafiz Rahman", futureDate, "09:00", "");
        Appointment second = service.bookAppointment("VKA8821", "Brake Check", bay2.id(), "Hafiz Rahman", futureDate, "11:00", "");

        AppointmentException ex = assertThrows(AppointmentException.class, () ->
                service.rescheduleAppointment(second.id(), futureDate, "09:00", bay2.id())
        );
        assertTrue(ex.getMessage().contains("Hafiz Rahman"));
    }

    @Test
    void cannotRescheduleOrCancelNonConfirmedAppointment() {
        LocalDate futureDate = LocalDate.now().plusDays(4);
        Appointment first = service.bookAppointment("SAG2113", "Oil Change", bay1.id(), "Hafiz Rahman", futureDate, "09:00", "");
        service.convertToWorkOrder(first.id());

        assertThrows(AppointmentException.class, () -> service.rescheduleAppointment(first.id(), futureDate.plusDays(1), "11:00", bay2.id()));
        assertThrows(AppointmentException.class, () -> service.cancelAppointment(first.id()));

        Appointment second = service.bookAppointment("VKA8821", "Brake Check", bay1.id(), "Kevin Tan", futureDate, "11:00", "");
        service.cancelAppointment(second.id());

        assertThrows(AppointmentException.class, () -> service.cancelAppointment(second.id()));
        assertThrows(AppointmentException.class, () -> service.rescheduleAppointment(second.id(), futureDate.plusDays(1), "14:00", bay2.id()));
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
                "SAG2113", "Oil Change", bay1.id(), "Hafiz Rahman", tomorrow, "16:00", ""
        );

        assertEquals(1, service.getUpcomingReminders().size());
        Appointment reminded = service.markReminderSent(booked.id());
        assertTrue(reminded.reminderSent());
        assertTrue(service.getUpcomingReminders().isEmpty());

        Appointment converted = service.convertToWorkOrder(booked.id());
        assertEquals(AppointmentStatus.CONVERTED_TO_WORK_ORDER, converted.status());
        assertNotNull(converted.workOrderId());
    }

    private static LocalDateTime nextSlotWithin24Hours() {
        LocalDateTime now = LocalDateTime.now();
        List<String> slots = List.of("09:00", "11:00", "14:00", "16:00");
        for (int dayOffset = 0; dayOffset <= 1; dayOffset++) {
            LocalDate d = now.toLocalDate().plusDays(dayOffset);
            for (String s : slots) {
                LocalDateTime candidate = LocalDateTime.of(d, LocalTime.parse(s));
                if (candidate.isAfter(now.plusMinutes(2)) && candidate.isBefore(now.plusHours(24))) {
                    return candidate;
                }
            }
        }
        throw new IllegalStateException("No slot found within 24 hours");
    }

    private static CustomerService stubCustomerService() {
        Map<Long, Customer> customers = Map.of(
                1L, new Customer(1L, "Nur", "Insyirah", "insyirah@example.com", "012-3456789"),
                2L, new Customer(2L, "Ahmad", "Zulkifli", "ahmad@example.com", "019-8765432")
        );
        Map<String, Vehicle> vehicles = Map.of(
                "SAG2113", new Vehicle("SAG2113", 1L, "Proton", "Saga", 2022, "PL123456789012345", LocalDate.now(), null, null),
                "VKA8821", new Vehicle("VKA8821", 2L, "Perodua", "Myvi", 2023, "PM987654321098765", LocalDate.now(), null, null)
        );
        return (CustomerService) Proxy.newProxyInstance(
                CustomerService.class.getClassLoader(),
                new Class<?>[]{CustomerService.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getVehicle" -> {
                        String plate = ((String) args[0]).strip().toUpperCase(Locale.ROOT);
                        Vehicle v = vehicles.get(plate);
                        if (v == null) {
                            throw new CustomerException("No vehicle " + plate);
                        }
                        yield v;
                    }
                    case "getCustomer" -> {
                        Customer c = customers.get((Long) args[0]);
                        if (c == null) {
                            throw new CustomerException("No customer " + args[0]);
                        }
                        yield c;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}