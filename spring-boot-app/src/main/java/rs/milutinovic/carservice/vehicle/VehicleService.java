package rs.milutinovic.carservice.vehicle;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.DuplicateResourceException;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.common.exception.ResourceNotFoundException;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerRepository;
import rs.milutinovic.carservice.vehicle.dto.VehicleRequest;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;

    @Transactional
    public Vehicle create(VehicleRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", request.customerId()));
        validateUnique(request.vin(), request.licensePlate(), null);

        Vehicle vehicle = Vehicle.builder()
                .customer(customer)
                .make(request.make())
                .model(request.model())
                .year(request.year())
                .vin(request.vin().toUpperCase())
                .licensePlate(request.licensePlate().toUpperCase())
                .build();
        return vehicleRepository.save(vehicle);
    }

    public Vehicle getById(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", id));
    }

    /**
     * Loads a vehicle to change it, and locks its row until the transaction ends. Two staff members changing the same
     * vehicle then take turns, and the second one is checked against what the first one saved.
     */
    @Transactional
    public Vehicle getForUpdate(Long id) {
        return vehicleRepository.findWithLockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", id));
    }

    /** Someone else's vehicle is reported as not found, so a customer cannot find out which ids exist. */
    public Vehicle getOwnedBy(Long id, Long customerId) {
        return vehicleRepository.findById(id)
                .filter(vehicle -> vehicle.getCustomer().getId().equals(customerId))
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", id));
    }

    /** Finds vehicles by plate, VIN, make and model, or owner name. */
    public Page<Vehicle> search(String text, Pageable pageable) {
        return vehicleRepository.search(text.strip(), pageable);
    }

    public Page<Vehicle> list(Pageable pageable) {
        return vehicleRepository.findAll(pageable);
    }

    public Page<Vehicle> listByCustomer(Long customerId, Pageable pageable) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer", customerId);
        }
        return vehicleRepository.findByCustomerId(customerId, pageable);
    }

    @Transactional
    public Vehicle update(Long id, VehicleRequest request) {
        Vehicle vehicle = getForUpdate(id);
        // the owner only changes through OwnershipTransferService, which checks the rules and keeps the history
        if (!vehicle.getCustomer().getId().equals(request.customerId())) {
            throw new InvalidStateException("To change the owner, record a JPJ transfer instead of editing the vehicle");
        }
        validateUnique(request.vin(), request.licensePlate(), id);

        vehicle.setMake(request.make());
        vehicle.setModel(request.model());
        vehicle.setYear(request.year());
        vehicle.setVin(request.vin().toUpperCase());
        vehicle.setLicensePlate(request.licensePlate().toUpperCase());
        return vehicle;
    }

    @Transactional
    public void delete(Long id) {
        Vehicle vehicle = getById(id);
        vehicleRepository.delete(vehicle);
    }

    private void validateUnique(String vin, String licensePlate, Long excludeId) {
        vehicleRepository.findByVinIgnoreCase(vin)
                .filter(existing -> !existing.getId().equals(excludeId))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("A vehicle with VIN " + vin + " already exists");
                });
        vehicleRepository.findByLicensePlateIgnoreCase(licensePlate)
                .filter(existing -> !existing.getId().equals(excludeId))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("A vehicle with license plate " + licensePlate + " already exists");
                });
    }
}
