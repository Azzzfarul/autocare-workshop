package rs.milutinovic.carservice.invoice.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Web pages for Module 5: Billing, Payment & Reports.
 *
 * <p>TODO (Neha): this is a placeholder so the navigation works. Replace it with the real pages
 * for your module. Put your templates in src/main/resources/templates/invoice/.
 */
@Controller
@RequestMapping("/billing")
public class BillingPageController {

    @GetMapping
    public String index(Model model) {
        model.addAttribute("pageTitle", "Billing");
        model.addAttribute("moduleName", "Module 5: Billing, Payment & Reports");
        model.addAttribute("owner", "Neha");
        return "coming-soon";
    }
}
