package rs.milutinovic.carservice.customer;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import rs.milutinovic.carservice.customer.dto.CustomerRequest;
import rs.milutinovic.carservice.customer.dto.CustomerResponse;

import java.net.URI;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customers")
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping
    @Operation(summary = "Create a customer", description = "409 if the email is already registered.")
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerRequest request) {
        Customer created = customerService.create(request);
        return ResponseEntity.created(URI.create("/api/customers/" + created.getId()))
                .body(CustomerResponse.from(created));
    }

    @GetMapping("/{id}")
    public CustomerResponse getById(@PathVariable Long id) {
        return CustomerResponse.from(customerService.getById(id));
    }

    @GetMapping
    public Page<CustomerResponse> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return customerService.list(pageable).map(CustomerResponse::from);
    }

    @PutMapping("/{id}")
    public CustomerResponse update(@PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
        return CustomerResponse.from(customerService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a customer", description = "422 if the customer still has vehicles on file.")
    public void delete(@PathVariable Long id) {
        customerService.delete(id);
    }
}
