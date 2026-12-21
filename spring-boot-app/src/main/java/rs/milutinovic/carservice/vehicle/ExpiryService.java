package rs.milutinovic.carservice.vehicle;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.InvalidStateException;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Road tax and insurance expiry: alerts and renewals.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExpiryService {

    private final VehicleRepository vehicleRepository;
    private final VehicleService vehicleService;

    /** Every expired or soon-to-expire document in the workshop, most urgent first. */
    public List<DocumentExpiry> alerts() {
        LocalDate limit = LocalDate.now().plusDays(ExpiryStatus.DUE_SOON_DAYS);
        return alertsFor(vehicleRepository.findByRoadTaxExpiryLessThanEqualOrInsuranceExpiryLessThanEqual(limit, limit));
    }

    public List<DocumentExpiry> alertsFor(Collection<Vehicle> vehicles) {
        return vehicles.stream()
                .flatMap(vehicle -> documentsOf(vehicle).stream())
                .filter(document -> document.status().needsAttention())
                .sorted(Comparator.comparing(DocumentExpiry::expiry))
                .toList();
    }

    public List<DocumentExpiry> documentsOf(Vehicle vehicle) {
        LocalDate today = LocalDate.now();
        return Arrays.stream(VehicleDocument.values())
                .map(document -> DocumentExpiry.of(vehicle, document, today)).toList();
    }

    @Transactional
    public void renew(Long vehicleId, VehicleDocument document, LocalDate newExpiry) {
        if (!newExpiry.isAfter(LocalDate.now())) {
            throw new InvalidStateException("The new expiry date must be in the future");
        }
        Vehicle vehicle = vehicleService.getForUpdate(vehicleId);
        switch (document) {
            case ROAD_TAX -> vehicle.setRoadTaxExpiry(newExpiry);
            case INSURANCE -> vehicle.setInsuranceExpiry(newExpiry);
        }
    }
}
