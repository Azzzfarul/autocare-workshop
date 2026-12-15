package rs.milutinovic.carservice.appointment.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import rs.milutinovic.carservice.appointment.AppointmentService;
import rs.milutinovic.carservice.appointment.WalkInStatus;
import rs.milutinovic.carservice.customer.CustomerRepository;
import rs.milutinovic.carservice.mechanic.MechanicRepository;
import rs.milutinovic.carservice.servicecatalog.ServiceTypeRepository;
import rs.milutinovic.carservice.vehicle.VehicleRepository;

import java.time.LocalDate;

@Controller
@RequestMapping("/appointments")
public class AppointmentPageController {

    private final AppointmentService appointmentService;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceTypeRepository serviceTypeRepository;
    private final MechanicRepository mechanicRepository;

    public AppointmentPageController(AppointmentService appointmentService,
                                     CustomerRepository customerRepository,
                                     VehicleRepository vehicleRepository,
                                     ServiceTypeRepository serviceTypeRepository,
                                     MechanicRepository mechanicRepository) {
        this.appointmentService = appointmentService;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceTypeRepository = serviceTypeRepository;
        this.mechanicRepository = mechanicRepository;
    }

    @GetMapping
    public String index(@RequestParam(required = false) LocalDate checkDate,
                        @RequestParam(required = false) String checkSlot,
                        Model model) {
        LocalDate targetDate = (checkDate != null) ? checkDate : LocalDate.now().plusDays(1);
        String targetSlot = (checkSlot != null && !checkSlot.isBlank()) ? checkSlot : "09:00";

        model.addAttribute("appointments", appointmentService.getAllAppointments());
        model.addAttribute("walkIns", appointmentService.getWalkInQueue());
        model.addAttribute("reminders", appointmentService.getUpcomingReminders());

        model.addAttribute("checkDate", targetDate);
        model.addAttribute("checkSlot", targetSlot);
        model.addAttribute("availableBays", appointmentService.getAvailableBays(targetDate, targetSlot));
        model.addAttribute("availableMechanics", appointmentService.getAvailableMechanics(targetDate, targetSlot));

        model.addAttribute("bays", appointmentService.getAllActiveBays());
        model.addAttribute("customers", customerRepository.findAll());
        model.addAttribute("vehicles", vehicleRepository.findAll());
        model.addAttribute("services", serviceTypeRepository.findAll());
        model.addAttribute("mechanics", mechanicRepository.findAll());
        return "appointments/index";
    }

    @PostMapping("/book")
    public String book(@RequestParam Long customerId,
                       @RequestParam Long vehicleId,
                       @RequestParam Long serviceTypeId,
                       @RequestParam Long bayId,
                       @RequestParam(required = false) Long mechanicId,
                       @RequestParam LocalDate appointmentDate,
                       @RequestParam String timeSlot,
                       @RequestParam(required = false) String notes,
                       RedirectAttributes ra) {
        try {
            appointmentService.bookAppointment(
                    customerId, vehicleId, serviceTypeId, bayId, mechanicId, appointmentDate, timeSlot, notes);
            ra.addFlashAttribute("successMessage", "Appointment booked successfully!");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/appointments";
    }

    @PostMapping("/{id}/reschedule")
    public String reschedule(@PathVariable Long id,
                             @RequestParam LocalDate newDate,
                             @RequestParam String newSlot,
                             @RequestParam Long newBayId,
                             RedirectAttributes ra) {
        try {
            appointmentService.rescheduleAppointment(id, newDate, newSlot, newBayId);
            ra.addFlashAttribute("successMessage", "Appointment rescheduled!");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/appointments";
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes ra) {
        try {
            appointmentService.cancelAppointment(id);
            ra.addFlashAttribute("successMessage", "Appointment cancelled.");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/appointments";
    }

    @PostMapping("/{id}/convert")
    public String convert(@PathVariable Long id, RedirectAttributes ra) {
        try {
            Long woId = appointmentService.convertToWorkOrder(id);
            ra.addFlashAttribute("successMessage", "Converted to Work Order #" + woId + "!");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/appointments";
    }

    @PostMapping("/{id}/remind")
    public String sendReminder(@PathVariable Long id, RedirectAttributes ra) {
        try {
            appointmentService.markReminderSent(id);
            ra.addFlashAttribute("successMessage", "Reminder marked as sent!");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/appointments";
    }

    @PostMapping("/walk-ins")
    public String addWalkIn(@RequestParam String customerName,
                            @RequestParam String phone,
                            @RequestParam String vehiclePlate,
                            @RequestParam Long serviceTypeId,
                            RedirectAttributes ra) {
        try {
            appointmentService.addWalkIn(customerName, phone, vehiclePlate, serviceTypeId);
            ra.addFlashAttribute("successMessage", "Walk-in added to queue!");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/appointments";
    }

    @PostMapping("/walk-ins/{id}/status")
    public String updateWalkIn(@PathVariable Long id,
                               @RequestParam WalkInStatus status,
                               RedirectAttributes ra) {
        try {
            appointmentService.updateWalkInStatus(id, status);
            ra.addFlashAttribute("successMessage", "Walk-in status updated to " + status);
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/appointments";
    }
}