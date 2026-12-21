package rs.milutinovic.carservice.vehicle;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Demo expiry dates and mileage for the two vehicles AppointmentDataSeeder adds, only while the mileage log is empty.
 */
@Component
@RequiredArgsConstructor
public class VehicleDataSeeder {

    private final VehicleRepository vehicleRepository;
    private final MileageReadingRepository readingRepository;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seed() {
        if (readingRepository.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now();
        // belongs to the demo customer login: road tax due soon, next service due by mileage
        vehicleRepository.findByLicensePlateIgnoreCase("VKA8821").ifPresent(myvi -> {
            myvi.setRoadTaxExpiry(today.plusDays(12));
            myvi.setInsuranceExpiry(today.plusMonths(7));
            reading(myvi, 41_200, today.minusDays(120), "Full synthetic oil change", true);
            reading(myvi, 45_100, today.minusDays(60), "Tyre rotation", false);
            reading(myvi, 48_700, today.minusDays(5), null, false);
        });
        vehicleRepository.findByLicensePlateIgnoreCase("SAG2113").ifPresent(saga -> {
            saga.setRoadTaxExpiry(today.plusMonths(4));
            saga.setInsuranceExpiry(today.minusDays(5));
        });
    }

    private void reading(Vehicle vehicle, int km, LocalDate date, String note, boolean service) {
        readingRepository.save(MileageReading.builder().vehicle(vehicle).km(km).date(date).note(note).service(service).build());
    }
}
