package rs.milutinovic.carservice.account.web;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import rs.milutinovic.carservice.account.AccountService;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.vehicle.ExpiryService;
import rs.milutinovic.carservice.vehicle.MileageService;
import rs.milutinovic.carservice.vehicle.Vehicle;
import rs.milutinovic.carservice.vehicle.VehicleService;
import rs.milutinovic.carservice.workorder.WorkOrderRepository;

import java.security.Principal;
import java.util.List;

/**
 * Customer portal, read-only. The customer always comes from the login, never from the address, and a vehicle is
 * only shown if that customer owns it.
 */
@Controller
@RequestMapping("/my")
@RequiredArgsConstructor
public class CustomerPortalPageController {

    private final AccountService accountService;
    private final VehicleService vehicleService;
    private final ExpiryService expiryService;
    private final MileageService mileageService;
    private final WorkOrderRepository workOrderRepository;

    @GetMapping
    public String index(Principal login, Model model) {
        Customer customer = accountService.customerOf(login.getName());
        List<Vehicle> vehicles = vehicleService.listByCustomer(customer.getId(), Pageable.unpaged()).getContent();
        model.addAttribute("customer", customer);
        model.addAttribute("vehicles", vehicles);
        model.addAttribute("alerts", expiryService.alertsFor(vehicles));
        return "account/portal";
    }

    @GetMapping("/vehicles/{id}")
    public String vehicle(@PathVariable Long id, Principal login, Model model) {
        Vehicle vehicle = vehicleService.getOwnedBy(id, accountService.customerOf(login.getName()).getId());
        model.addAttribute("vehicle", vehicle);
        model.addAttribute("documents", expiryService.documentsOf(vehicle));
        model.addAttribute("prediction", mileageService.predictNextService(vehicle));
        model.addAttribute("readings", mileageService.readingsOf(id));
        model.addAttribute("workOrders", workOrderRepository.findByVehicleId(id, Pageable.unpaged(Sort.by("id").descending())).getContent());
        return "account/portal-vehicle";
    }
}
