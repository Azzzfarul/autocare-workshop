package rs.milutinovic.carservice.inventory.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Web pages for Module 4: Parts Inventory & Procurement.
 *
 * <p>TODO (Yong Yew Sing): this is a placeholder so the navigation works. Replace it with the real pages
 * for your module. Put your templates in src/main/resources/templates/inventory/.
 */
@Controller
@RequestMapping("/inventory")
public class InventoryPageController {

    @GetMapping
    public String index(Model model) {
        model.addAttribute("pageTitle", "Inventory");
        model.addAttribute("moduleName", "Module 4: Parts Inventory & Procurement");
        model.addAttribute("owner", "Yong Yew Sing");
        return "coming-soon";
    }
}
