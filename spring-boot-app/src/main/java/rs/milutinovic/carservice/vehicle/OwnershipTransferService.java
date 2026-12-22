package rs.milutinovic.carservice.vehicle;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.customer.Customer;
import rs.milutinovic.carservice.customer.CustomerService;
import rs.milutinovic.carservice.workorder.WorkOrderRepository;

import java.time.LocalDate;
import java.util.List;

/**
 * Updates a vehicle's owner after a JPJ transfer and keeps the history.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OwnershipTransferService {

    private static final int MAX_REFERENCE_LENGTH = 50;

    private final OwnershipTransferRepository transferRepository;
    private final VehicleService vehicleService;
    private final CustomerService customerService;
    private final WorkOrderRepository workOrderRepository;

    @Transactional
    public OwnershipTransfer transfer(Long vehicleId, Long newOwnerId, String jpjReference, LocalDate transferDate,
                                      String recordedBy) {
        Vehicle vehicle = vehicleService.getForUpdate(vehicleId);
        Customer newOwner = customerService.getById(newOwnerId);
        Customer oldOwner = vehicle.getCustomer();

        if (jpjReference.isBlank() || jpjReference.strip().length() > MAX_REFERENCE_LENGTH) {
            throw new InvalidStateException("Enter the JPJ transfer reference (up to " + MAX_REFERENCE_LENGTH + " characters)");
        }
        if (transferDate.isAfter(LocalDate.now())) {
            throw new InvalidStateException("The transfer date cannot be in the future");
        }
        if (oldOwner.getId().equals(newOwner.getId())) {
            throw new InvalidStateException("The new owner must be different from the current owner");
        }
        boolean openWorkOrder = workOrderRepository.findByVehicleId(vehicleId, Pageable.unpaged()).stream()
                .anyMatch(workOrder -> !workOrder.getStatus().isTerminal());
        if (openWorkOrder) {
            throw new InvalidStateException("This vehicle has an open work order. Complete or cancel it before changing the owner");
        }

        vehicle.setCustomer(newOwner);
        return transferRepository.save(OwnershipTransfer.builder()
                .vehicle(vehicle).fromCustomer(oldOwner).toCustomer(newOwner)
                .jpjReference(jpjReference.strip()).transferDate(transferDate).recordedBy(recordedBy).build());
    }

    public List<OwnershipTransfer> historyOf(Long vehicleId) {
        return transferRepository.findByVehicleIdOrderByIdDesc(vehicleId);
    }
}
