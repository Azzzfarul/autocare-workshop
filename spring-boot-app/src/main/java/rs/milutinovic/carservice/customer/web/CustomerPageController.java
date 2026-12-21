package rs.milutinovic.carservice.customer.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import rs.milutinovic.carservice.account.UserAccountRepository;
import rs.milutinovic.carservice.common.web.PageActions;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerService;
import rs.milutinovic.carservice.customer.dto.CustomerRequest;
import rs.milutinovic.carservice.vehicle.VehicleService;

import java.util.Optional;

/**
 * Staff pages for customers: search, detail, create, edit, delete.
 */
@Controller
@RequestMapping("/customers")
@RequiredArgsConstructor
public class CustomerPageController {

    private static final int PAGE_SIZE = 20;

    private final CustomerService customerService;
    private final VehicleService vehicleService;
    private final UserAccountRepository accountRepository;

    @GetMapping
    public String index(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("q", q);
        model.addAttribute("customers", customerService.search(q,
                PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by("firstName", "lastName", "id"))));
        return "customer/index";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("customer", customerService.getById(id));
        model.addAttribute("vehicles", vehicleService.listByCustomer(id, Pageable.unpaged()).getContent());
        model.addAttribute("account", accountRepository.findByCustomerId(id).orElse(null));
        return "customer/detail";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        return form(model, null, new CustomerRequest(null, null, null, null, null));
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") CustomerRequest form, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        return saved(PageActions.submit(binding, () -> customerService.create(form)), null, model, redirect);
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Customer c = customerService.getById(id);
        return form(model, id, new CustomerRequest(c.getFirstName(), c.getLastName(), c.getEmail(), c.getPhone(), c.getAddress()));
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") CustomerRequest form, BindingResult binding,
                         Model model, RedirectAttributes redirect) {
        return saved(PageActions.submit(binding, () -> customerService.update(id, form)), id, model, redirect);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        boolean deleted = PageActions.run(redirect, "Customer deleted", () -> customerService.delete(id));
        return deleted ? "redirect:/customers" : "redirect:/customers/" + id;
    }

    private String saved(Optional<Customer> customer, Long id, Model model, RedirectAttributes redirect) {
        if (customer.isEmpty()) {
            model.addAttribute("id", id);
            return "customer/form";
        }
        redirect.addFlashAttribute("successMessage", "Customer saved");
        return "redirect:/customers/" + customer.get().getId();
    }

    private String form(Model model, Long id, CustomerRequest form) {
        model.addAttribute("id", id);
        model.addAttribute("form", form);
        return "customer/form";
    }
}
