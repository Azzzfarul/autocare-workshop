package rs.milutinovic.carservice.account.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import rs.milutinovic.carservice.account.AccountService;
import rs.milutinovic.carservice.account.Role;
import rs.milutinovic.carservice.account.dto.StaffAccountRequest;
import rs.milutinovic.carservice.common.web.PageActions;

import java.security.Principal;

/**
 * Admin only: create staff logins, and disable or enable any login.
 */
@Controller
@RequestMapping("/admin/accounts")
@RequiredArgsConstructor
public class AccountPageController {

    private final AccountService accountService;

    @GetMapping
    public String index(Model model) {
        model.addAttribute("form", new StaffAccountRequest(null, null, Role.SERVICE_ADVISOR));
        return page(model);
    }

    @PostMapping
    public String createStaff(@Valid @ModelAttribute("form") StaffAccountRequest form, BindingResult binding,
                              Model model, RedirectAttributes redirect) {
        if (PageActions.submit(binding, () -> accountService.createStaff(form)).isEmpty()) {
            return page(model);
        }
        redirect.addFlashAttribute("successMessage", "Account created for " + form.email());
        return "redirect:/admin/accounts";
    }

    @PostMapping("/{id}/enabled")
    public String setEnabled(@PathVariable Long id, @RequestParam boolean enabled, Principal admin,
                             RedirectAttributes redirect) {
        PageActions.run(redirect, enabled ? "Account enabled" : "Account disabled",
                () -> accountService.setEnabled(id, enabled, admin.getName()));
        return "redirect:/admin/accounts";
    }

    private String page(Model model) {
        model.addAttribute("accounts", accountService.list());
        return "account/accounts";
    }
}
