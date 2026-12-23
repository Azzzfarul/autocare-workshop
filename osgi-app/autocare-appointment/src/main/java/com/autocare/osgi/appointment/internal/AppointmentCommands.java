package com.autocare.osgi.appointment.internal;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import com.autocare.osgi.appointment.api.Appointment;
import com.autocare.osgi.appointment.api.AppointmentException;
import com.autocare.osgi.appointment.api.AppointmentService;
import com.autocare.osgi.appointment.api.ServiceBay;
import com.autocare.osgi.appointment.api.WalkInEntry;
import com.autocare.osgi.appointment.api.WalkInStatus;

@Component(
        service = AppointmentCommands.class,
        property = {
                "osgi.command.scope=appointment",
                "osgi.command.function=bays",
                "osgi.command.function=list",
                "osgi.command.function=avail",
                "osgi.command.function=book",
                "osgi.command.function=reschedule",
                "osgi.command.function=cancel",
                "osgi.command.function=walkin",
                "osgi.command.function=walkins",
                "osgi.command.function=walkinStatus",
                "osgi.command.function=convert",
                "osgi.command.function=reminders",
                "osgi.command.function=remind"
        }
)
public class AppointmentCommands {

    @Reference
    private AppointmentService service;

    public void bays() {
        service.listBays().forEach(b ->
                System.out.printf("#%d %s (%s)%n", b.id(), b.name(), b.bayType()));
    }

    public void list() {
        List<Appointment> all = service.listAppointments();
        if (all.isEmpty()) {
            System.out.println("No appointments found.");
            return;
        }
        all.forEach(a -> System.out.printf(
                "#%d | %s %s | %s (%s) | %s | %s | %s | %s%s%n",
                a.id(), a.appointmentDate(), a.timeSlot(),
                a.customerName(), a.vehiclePlate(), a.serviceName(),
                a.bayName(), a.mechanicName(), a.status(),
                a.workOrderId() != null ? " [WO #" + a.workOrderId() + "]" : ""
        ));
    }

    public void avail(String date, String slot) {
        run(() -> {
            LocalDate d = LocalDate.parse(date);
            List<ServiceBay> freeBays = service.getAvailableBays(d, slot);
            List<String> freeMechs = service.getAvailableMechanics(d, slot);
            System.out.println("Available Bays for " + d + " " + slot + ": "
                    + freeBays.stream().map(ServiceBay::name).toList());
            System.out.println("Available Mechanics for " + d + " " + slot + ": " + freeMechs);
        });
    }

    public void book(String plate, String serviceName, long bayId,
                     String mechanic, String date, String slot) {
        run(() -> {
            Appointment a = service.bookAppointment(
                    plate, serviceName, bayId, mechanic,
                    LocalDate.parse(date), slot, ""
            );
            System.out.println("Booked appointment #" + a.id() + " for " + a.customerName()
                    + " (" + a.vehiclePlate() + ") on " + a.appointmentDate() + " at " + a.timeSlot());
        });
    }

    public void reschedule(long id, String newDate, String newSlot, long newBayId) {
        run(() -> {
            Appointment a = service.rescheduleAppointment(id, LocalDate.parse(newDate), newSlot, newBayId);
            System.out.println("Rescheduled appointment #" + a.id() + " to "
                    + a.appointmentDate() + " " + a.timeSlot() + " (" + a.bayName() + ")");
        });
    }

    public void cancel(long id) {
        run(() -> {
            Appointment a = service.cancelAppointment(id);
            System.out.println("Cancelled appointment #" + a.id() + " -> " + a.status());
        });
    }

    public void walkin(String customerName, String phone, String plate, String serviceName) {
        run(() -> {
            WalkInEntry w = service.addWalkIn(customerName, phone, plate, serviceName);
            System.out.println("Added walk-in " + w.queueNumber() + " for " + w.customerName());
        });
    }

    public void walkins() {
        List<WalkInEntry> all = service.listWalkIns();
        if (all.isEmpty()) {
            System.out.println("Walk-in queue is empty.");
            return;
        }
        all.forEach(w -> System.out.printf("%s | %s (%s) | %s | %s | %s%n",
                w.queueNumber(), w.customerName(), w.phone(), w.vehiclePlate(), w.serviceName(), w.status()));
    }

    public void walkinStatus(long id, String status) {
        run(() -> {
            WalkInStatus parsed;
            try {
                parsed = WalkInStatus.valueOf(status.strip().toUpperCase());
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid status '" + status + "'. Use WAITING, IN_SERVICE, or DONE.");
                return;
            }
            WalkInEntry w = service.updateWalkInStatus(id, parsed);
            System.out.println("Updated " + w.queueNumber() + " -> " + w.status());
        });
    }

    public void convert(long id) {
        run(() -> {
            Appointment a = service.convertToWorkOrder(id);
            System.out.println("Converted appointment #" + a.id() + " -> WO #" + a.workOrderId());
        });
    }

    public void reminders() {
        List<Appointment> due = service.getUpcomingReminders();
        if (due.isEmpty()) {
            System.out.println("No pending reminders.");
            return;
        }
        due.forEach(a -> System.out.printf("REMINDER #%d: %s (%s) on %s at %s%n",
                a.id(), a.customerName(), a.vehiclePlate(), a.appointmentDate(), a.timeSlot()));
    }

    public void remind(long id) {
        run(() -> {
            Appointment a = service.markReminderSent(id);
            System.out.println("Reminder marked sent for appointment #" + a.id());
        });
    }

    private static void run(Runnable action) {
        try {
            action.run();
        } catch (AppointmentException e) {
            System.out.println("Refused: " + e.getMessage());
        } catch (DateTimeParseException e) {
            System.out.println("Invalid date. Use YYYY-MM-DD (for example 2026-12-25).");
        }
    }
}