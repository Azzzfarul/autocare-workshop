package rs.milutinovic.carservice.customer.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Web pages for Module 1: Customer & Vehicle Management.
 *
 * <p>TODO (Azfarul): this is a placeholder so the navigation works. Replace it with the real pages
 * for your module. Put your templates in src/main/resources/templates/customer/.
 */
@Controller
@RequestMapping("/customers")
public class CustomerPageController {

    @GetMapping
    public String index(Model model) {
        model.addAttribute("pageTitle", "Customers & Vehicles");
        model.addAttribute("moduleName", "Module 1: Customer & Vehicle Management");
        model.addAttribute("owner", "Azfarul");
        return "coming-soon";
    }
}
