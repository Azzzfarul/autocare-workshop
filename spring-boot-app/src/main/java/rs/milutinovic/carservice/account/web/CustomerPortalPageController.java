package rs.milutinovic.carservice.account.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Customer portal (Module 1).
 *
 * <p>TODO (Azfarul): placeholder so customers have a page to land on after login. Replace it with their own
 * profile, vehicles and service history.
 */
@Controller
@RequestMapping("/my")
public class CustomerPortalPageController {

    @GetMapping
    public String index(Model model) {
        model.addAttribute("pageTitle", "My AutoCare");
        model.addAttribute("moduleName", "Module 1: Customer & Vehicle Management");
        model.addAttribute("owner", "Azfarul");
        return "coming-soon";
    }
}
