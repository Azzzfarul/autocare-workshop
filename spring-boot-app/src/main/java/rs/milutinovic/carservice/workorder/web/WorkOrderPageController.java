package rs.milutinovic.carservice.workorder.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Web pages for Module 3: Work Order & Mechanic Workflow.
 *
 * <p>TODO (Dong Mingkang): this is a placeholder so the navigation works. Replace it with the real pages
 * for your module. Put your templates in src/main/resources/templates/workorder/.
 */
@Controller
@RequestMapping("/work-orders")
public class WorkOrderPageController {

    @GetMapping
    public String index(Model model) {
        model.addAttribute("pageTitle", "Work Orders");
        model.addAttribute("moduleName", "Module 3: Work Order & Mechanic Workflow");
        model.addAttribute("owner", "Dong Mingkang");
        return "coming-soon";
    }
}
