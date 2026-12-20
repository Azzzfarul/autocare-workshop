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
    public record ModuleLink(int number, String name, String summary, String owner, String path) {
    }

    private static final List<ModuleLink> MODULES = List.of(
            new ModuleLink(1, "Customer & Vehicle Management",
                    "Customers, vehicles, login and roles, ownership transfer, expiry alerts.",
                    "Azfarul", "/customers"),
            new ModuleLink(2, "Appointment Booking & Scheduling",
                    "Book, reschedule and cancel service appointments, walk-in queue.",
                    "Insyirah", "/appointments"),
            new ModuleLink(3, "Work Order & Mechanic Workflow",
                    "Diagnosis and quotation, mechanic assignment, job tracking, quality check.",
                    "Dong Mingkang", "/work-orders"),
            new ModuleLink(4, "Parts Inventory & Procurement",
                    "Parts catalogue, stock levels, low-stock alerts, purchase orders.",
                    "Yong Yew Sing", "/inventory"),
            new ModuleLink(5, "Billing, Payment & Reports",
                    "Invoices, discounts and warranty, simulated payment, reports.",
                    "Neha", "/billing"));

    @GetMapping("/")
    public String home(Model model, HttpServletRequest request) {
        if (request.isUserInRole("CUSTOMER")) {
            return "redirect:/my";
        }
        model.addAttribute("modules", MODULES);
        return "index";
    }
}
