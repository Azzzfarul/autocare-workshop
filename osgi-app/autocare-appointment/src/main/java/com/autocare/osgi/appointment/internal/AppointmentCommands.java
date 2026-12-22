package com.autocare.osgi.appointment.internal;

import com.autocare.osgi.appointment.api.Appointment;
import com.autocare.osgi.appointment.api.AppointmentService;
import com.autocare.osgi.appointment.api.ServiceBay;
import com.autocare.osgi.appointment.api.WalkInEntry;
import com.autocare.osgi.appointment.api.WalkInStatus;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.time.LocalDate;
import java.util.List;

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
        LocalDate d = LocalDate.parse(date);
        List<ServiceBay> freeBays = service.getAvailableBays(d, slot);
        List<String> freeMechs = service.getAvailableMechanics(d, slot);
        System.out.println("Available Bays for " + d + " " + slot + ": "
                + freeBays.stream().map(ServiceBay::name).toList());
        System.out.println("Available Mechanics for " + d + " " + slot + ": " + freeMechs);
    }

    public void book(long customerId, String customerName, long vehicleId, String plate,
                     String serviceName, long bayId, String mechanic, String date, String slot) {
        Appointment a = service.bookAppointment(
                customerId, customerName, vehicleId, plate, serviceName, bayId, mechanic,
                LocalDate.parse(date), slot, ""
        );
        System.out.println("Booked appointment #" + a.id() + " for " + a.customerName()
                + " on " + a.appointmentDate() + " at " + a.timeSlot());
    }

    public void reschedule(long id, String newDate, String newSlot, long newBayId) {
        Appointment a = service.rescheduleAppointment(id, LocalDate.parse(newDate), newSlot, newBayId);
        System.out.println("Rescheduled appointment #" + a.id() + " to "
                + a.appointmentDate() + " " + a.timeSlot() + " (" + a.bayName() + ")");
    }

    public void cancel(long id) {
        Appointment a = service.cancelAppointment(id);
        System.out.println("Cancelled appointment #" + a.id() + " -> " + a.status());
    }

    public void walkin(String customerName, String phone, String plate, String serviceName) {
        WalkInEntry w = service.addWalkIn(customerName, phone, plate, serviceName);
        System.out.println("Added walk-in " + w.queueNumber() + " for " + w.customerName());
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
        WalkInEntry w = service.updateWalkInStatus(id, WalkInStatus.valueOf(status.toUpperCase()));
        System.out.println("Updated " + w.queueNumber() + " -> " + w.status());
    }

    public void convert(long id) {
        Appointment a = service.convertToWorkOrder(id);
        System.out.println("Converted appointment #" + a.id() + " -> WO #" + a.workOrderId());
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
        Appointment a = service.markReminderSent(id);
        System.out.println("Reminder marked sent for appointment #" + a.id());
    }
}