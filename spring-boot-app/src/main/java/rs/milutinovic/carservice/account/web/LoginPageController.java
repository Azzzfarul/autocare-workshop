package rs.milutinovic.carservice.account.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Shows the login form. Spring Security handles the POST to /login and /logout.
 */
@Controller
public class LoginPageController {

    @GetMapping("/login")
    public String login() {
        return "account/login";
    }
}
