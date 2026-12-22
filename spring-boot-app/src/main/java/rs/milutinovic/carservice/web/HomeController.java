package rs.milutinovic.carservice.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/**
 * Home page: a dashboard linking to the five modules. Customers go to their own portal instead.
 */
@Controller
public class HomeController {

    /** One card on the home page. */
    public record ModuleLink(String name, String summary, String path) {
    }

    private static final List<ModuleLink> MODULES = List.of(
            new ModuleLink("Customer & Vehicle Management",
                    "Customers and vehicles, owner updates after JPJ transfer, renewal alerts, mileage.",
                    "/customers"),
            new ModuleLink("Appointment Booking & Scheduling",
                    "Book, reschedule and cancel service appointments, walk-in queue.",
                    "/appointments"),
            new ModuleLink("Work Order & Mechanic Workflow",
                    "Diagnosis and quotation, mechanic assignment, job tracking, quality check.",
                    "/work-orders"),
            new ModuleLink("Parts Inventory & Procurement",
                    "Parts catalogue, stock levels, low-stock alerts, purchase orders.",
                    "/inventory"),
            new ModuleLink("Billing, Payment & Reports",
                    "Invoices, discounts and warranty, payments, reports.",
                    "/billing"));

    @GetMapping("/")
    public String home(Model model, HttpServletRequest request) {
        if (request.isUserInRole("CUSTOMER")) {
            return "redirect:/my";
        }
        model.addAttribute("modules", MODULES);
        return "index";
    }
}
