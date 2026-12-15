package rs.milutinovic.carservice.appointment;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import rs.milutinovic.carservice.mechanic.Mechanic;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @GetMapping
    public List<Appointment> getAll() {
        return appointmentService.getAllAppointments();
    }

    @GetMapping("/availability")
    public Map<String, Object> checkAvailability(@RequestParam LocalDate date,
                                                 @RequestParam String slot) {
        List<ServiceBay> availableBays = appointmentService.getAvailableBays(date, slot);
        List<Mechanic> availableMechanics = appointmentService.getAvailableMechanics(date, slot);
        return Map.of(
                "date", date,
                "slot", slot,
                "availableBays", availableBays,
                "availableMechanics", availableMechanics
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Appointment book(@RequestParam Long customerId,
                            @RequestParam Long vehicleId,
                            @RequestParam Long serviceTypeId,
                            @RequestParam Long bayId,
                            @RequestParam(required = false) Long mechanicId,
                            @RequestParam LocalDate date,
                            @RequestParam String slot,
                            @RequestParam(required = false) String notes) {
        return appointmentService.bookAppointment(
                customerId, vehicleId, serviceTypeId, bayId, mechanicId, date, slot, notes);
    }

    @PutMapping("/{id}/reschedule")
    public Appointment reschedule(@PathVariable Long id,
                                  @RequestParam LocalDate newDate,
                                  @RequestParam String newSlot,
                                  @RequestParam Long newBayId) {
        return appointmentService.rescheduleAppointment(id, newDate, newSlot, newBayId);
    }

    @PatchMapping("/{id}/cancel")
    public Appointment cancel(@PathVariable Long id) {
        return appointmentService.cancelAppointment(id);
    }

    @PostMapping("/{id}/convert")
    public Map<String, Long> convertToWorkOrder(@PathVariable Long id) {
        Long workOrderId = appointmentService.convertToWorkOrder(id);
        return Map.of("workOrderId", workOrderId);
    }

    @GetMapping("/reminders")
    public List<Appointment> upcomingReminders() {
        return appointmentService.getUpcomingReminders();
    }

    @PatchMapping("/{id}/reminder-sent")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markReminderSent(@PathVariable Long id) {
        appointmentService.markReminderSent(id);
    }

    @GetMapping("/walk-ins")
    public List<WalkInEntry> getWalkIns() {
        return appointmentService.getWalkInQueue();
    }

    @PostMapping("/walk-ins")
    @ResponseStatus(HttpStatus.CREATED)
    public WalkInEntry addWalkIn(@RequestParam String customerName,
                                 @RequestParam String phone,
                                 @RequestParam String vehiclePlate,
                                 @RequestParam Long serviceTypeId) {
        return appointmentService.addWalkIn(customerName, phone, vehiclePlate, serviceTypeId);
    }

    @PatchMapping("/walk-ins/{id}/status")
    public WalkInEntry updateWalkInStatus(@PathVariable Long id,
                                          @RequestParam WalkInStatus status) {
        return appointmentService.updateWalkInStatus(id, status);
    }
}