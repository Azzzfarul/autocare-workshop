package rs.milutinovic.carservice.customer;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.DuplicateResourceException;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.common.exception.ResourceNotFoundException;
import rs.milutinovic.carservice.customer.dto.CustomerRequest;
import rs.milutinovic.carservice.vehicle.VehicleRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;

    @Transactional
    public Customer create(CustomerRequest request) {
        if (customerRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("A customer with email " + request.email() + " already exists");
        }
        Customer customer = Customer.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(request.email())
                .phone(request.phone())
                .address(request.address())
                .build();
        return customerRepository.save(customer);
    }

    public Customer getById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    /** Finds customers by name, email, phone or the plate of a vehicle they own. */
    public Page<Customer> search(String text, Pageable pageable) {
        return customerRepository.search(text.strip(), pageable);
    }

    public Page<Customer> list(Pageable pageable) {
        return customerRepository.findAll(pageable);
    }

    @Transactional
    public Customer update(Long id, CustomerRequest request) {
        Customer customer = getById(id);
        if (!customer.getEmail().equalsIgnoreCase(request.email())
                && customerRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("A customer with email " + request.email() + " already exists");
        }
        customer.setFirstName(request.firstName());
        customer.setLastName(request.lastName());
        customer.setEmail(request.email());
        customer.setPhone(request.phone());
        customer.setAddress(request.address());
        return customer;
    }

    @Transactional
    public void delete(Long id) {
        Customer customer = getById(id);
        if (vehicleRepository.existsByCustomerId(customer.getId())) {
            throw new InvalidStateException(
                    "Cannot delete customer " + id + ": they still have vehicles on file. Remove the vehicles first.");
        }
        customerRepository.delete(customer);
    }
}
