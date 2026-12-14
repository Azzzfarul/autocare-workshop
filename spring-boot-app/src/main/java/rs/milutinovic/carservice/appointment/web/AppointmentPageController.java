package rs.milutinovic.carservice.appointment.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Web pages for Module 2: Appointment Booking & Scheduling.
 *
 * <p>TODO (Insyirah): this is a placeholder so the navigation works. Replace it with the real pages
 * for your module. Put your templates in src/main/resources/templates/appointment/.
 */
@Controller
@RequestMapping("/appointments")
public class AppointmentPageController {

    @GetMapping
    public String index(Model model) {
        model.addAttribute("pageTitle", "Appointments");
        model.addAttribute("moduleName", "Module 2: Appointment Booking & Scheduling");
        model.addAttribute("owner", "Insyirah");
        return "coming-soon";
    }
}
