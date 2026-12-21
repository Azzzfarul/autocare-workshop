package rs.milutinovic.carservice.vehicle;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.InvalidStateException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Mileage log and next-service prediction.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MileageService {

    private static final int MAX_KM = 2_000_000;

    private final MileageReadingRepository readingRepository;
    private final VehicleService vehicleService;

    @Transactional
    public MileageReading addReading(Long vehicleId, int km, LocalDate date, String note, boolean service) {
        Vehicle vehicle = vehicleService.getForUpdate(vehicleId);
        if (km < 0 || km > MAX_KM) {
            throw new InvalidStateException("Mileage must be between 0 and " + MAX_KM + " km");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new InvalidStateException("The reading date cannot be in the future");
        }
        // an older reading may be added later, so compare with the readings on both sides of its date
        for (MileageReading other : readingsOf(vehicleId)) {
            if (!other.getDate().isAfter(date) && other.getKm() > km) {
                throw new InvalidStateException("Mileage cannot be lower than the " + other.getKm() + " km recorded on " + other.getDate());
            }
            if (other.getDate().isAfter(date) && other.getKm() < km) {
                throw new InvalidStateException("Mileage cannot be higher than the " + other.getKm() + " km recorded later, on " + other.getDate());
            }
        }
        return readingRepository.save(MileageReading.builder()
                .vehicle(vehicle).km(km).date(date).note(note).service(service).build());
    }

    /** Oldest first. */
    public List<MileageReading> readingsOf(Long vehicleId) {
        return readingRepository.findByVehicleIdOrderByDateAscKmAsc(vehicleId);
    }

    public ServicePrediction predictNextService(Vehicle vehicle) {
        return ServicePrediction.of(readingsOf(vehicle.getId()),
                LocalDate.ofInstant(vehicle.getCreatedAt(), ZoneId.systemDefault()));
    }
}
