package rs.milutinovic.carservice.vehicle.web;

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
import rs.milutinovic.carservice.common.web.PageActions;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerService;
import rs.milutinovic.carservice.vehicle.*;
import rs.milutinovic.carservice.vehicle.dto.VehicleRequest;
import rs.milutinovic.carservice.workorder.WorkOrderRepository;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

/**
 * Staff pages for vehicles: search, detail, create, edit, delete, owner update after a JPJ transfer,
 * road tax and insurance renewals, and the mileage log.
 */
@Controller
@RequestMapping("/vehicles")
@RequiredArgsConstructor
public class VehiclePageController {

    private static final int PAGE_SIZE = 20;

    private final VehicleService vehicleService;
    private final CustomerService customerService;
    private final OwnershipTransferService transferService;
    private final ExpiryService expiryService;
    private final MileageService mileageService;
    private final WorkOrderRepository workOrderRepository;

    @GetMapping
    public String index(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("q", q);
        model.addAttribute("vehicles", vehicleService.search(q,
                PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by("licensePlate"))));
        return "vehicle/index";
    }

    @GetMapping("/alerts")
    public String alerts(Model model) {
        model.addAttribute("alerts", expiryService.alerts());
        return "vehicle/alerts";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Vehicle vehicle = vehicleService.getById(id);
        model.addAttribute("vehicle", vehicle);
        model.addAttribute("documents", expiryService.documentsOf(vehicle));
        model.addAttribute("prediction", mileageService.predictNextService(vehicle));
        model.addAttribute("readings", mileageService.readingsOf(id));
        model.addAttribute("transfers", transferService.historyOf(id));
        model.addAttribute("workOrders", workOrderRepository.findByVehicleId(id, Pageable.unpaged(Sort.by("id").descending())).getContent());
        model.addAttribute("otherCustomers", allCustomers().stream()
                .filter(customer -> !customer.getId().equals(vehicle.getCustomer().getId())).toList());
        model.addAttribute("today", LocalDate.now());
        return "vehicle/detail";
    }

    // ---------- Create, edit, delete ----------

    @GetMapping("/new")
    public String newForm(@RequestParam(required = false) Long customerId, Model model) {
        model.addAttribute("form", new VehicleRequest(customerId, null, null, null, null, null));
        return form(model, null);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") VehicleRequest form, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        return PageActions.submit(binding, () -> vehicleService.create(form))
                .map(vehicle -> saved(vehicle, redirect)).orElseGet(() -> form(model, null));
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Vehicle v = vehicleService.getById(id);
        model.addAttribute("form", new VehicleRequest(v.getCustomer().getId(), v.getMake(), v.getModel(), v.getYear(),
                v.getVin(), v.getLicensePlate()));
        return form(model, id);
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") VehicleRequest form, BindingResult binding,
                         Model model, RedirectAttributes redirect) {
        return PageActions.submit(binding, () -> vehicleService.update(id, form))
                .map(vehicle -> saved(vehicle, redirect)).orElseGet(() -> form(model, id));
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        boolean deleted = PageActions.run(redirect, "Vehicle deleted", () -> vehicleService.delete(id));
        return deleted ? "redirect:/vehicles" : "redirect:/vehicles/" + id;
    }

    // ---------- Owner, renewals, mileage ----------

    @PostMapping("/{id}/transfer")
    public String transfer(@PathVariable Long id, @RequestParam Long newOwnerId, @RequestParam String jpjReference,
                           @RequestParam LocalDate transferDate, Principal staff, RedirectAttributes redirect) {
        PageActions.run(redirect, "Owner updated",
                () -> transferService.transfer(id, newOwnerId, jpjReference, transferDate, staff.getName()));
        return "redirect:/vehicles/" + id;
    }

    @PostMapping("/{id}/renewals")
    public String renew(@PathVariable Long id, @RequestParam VehicleDocument document, @RequestParam LocalDate newExpiry,
                        RedirectAttributes redirect) {
        PageActions.run(redirect, document.getLabel() + " renewed until " + newExpiry,
                () -> expiryService.renew(id, document, newExpiry));
        return "redirect:/vehicles/" + id;
    }

    @PostMapping("/{id}/mileage")
    public String addReading(@PathVariable Long id, @RequestParam int km, @RequestParam LocalDate date,
                             @RequestParam(required = false) String note, @RequestParam(defaultValue = "false") boolean service,
                             RedirectAttributes redirect) {
        PageActions.run(redirect, "Mileage recorded", () -> mileageService.addReading(id, km, date, note, service));
        return "redirect:/vehicles/" + id;
    }

    private String saved(Vehicle vehicle, RedirectAttributes redirect) {
        redirect.addFlashAttribute("successMessage", "Vehicle saved");
        return "redirect:/vehicles/" + vehicle.getId();
    }

    private String form(Model model, Long id) {
        model.addAttribute("id", id);
        model.addAttribute("customers", allCustomers());
        return "vehicle/form";
    }

    private List<Customer> allCustomers() {
        return customerService.list(Pageable.unpaged(Sort.by("firstName", "lastName"))).getContent();
    }
}
