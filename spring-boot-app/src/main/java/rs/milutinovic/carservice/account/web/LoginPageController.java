package rs.milutinovic.carservice.account.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import rs.milutinovic.carservice.account.AccountService;
import rs.milutinovic.carservice.account.dto.RegistrationRequest;
import rs.milutinovic.carservice.common.web.PageActions;

/**
 * Login form and customer registration. Spring Security handles the POST to /login and /logout.
 */
@Controller
@RequiredArgsConstructor
public class LoginPageController {

    private final AccountService accountService;

    @GetMapping("/login")
    public String login() {
        return "account/login";
    }

    @GetMapping("/register")
    public String registrationForm(Model model) {
        model.addAttribute("form", new RegistrationRequest(null, null, null, null, null, null));
        return "account/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegistrationRequest form, BindingResult binding) {
        return PageActions.submit(binding, () -> accountService.register(form)).isPresent()
                ? "redirect:/login?registered"
                : "account/register";
    }
}
