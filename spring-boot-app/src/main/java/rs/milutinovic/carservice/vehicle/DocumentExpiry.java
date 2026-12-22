package rs.milutinovic.carservice.vehicle;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Where one document of one vehicle stands today. {@code expiry} is null when nobody has recorded it yet.
 */
public record DocumentExpiry(Vehicle vehicle, VehicleDocument document, LocalDate expiry, ExpiryStatus status) {

    static DocumentExpiry of(Vehicle vehicle, VehicleDocument document, LocalDate today) {
        LocalDate expiry = document == VehicleDocument.ROAD_TAX ? vehicle.getRoadTaxExpiry() : vehicle.getInsuranceExpiry();
        return new DocumentExpiry(vehicle, document, expiry, ExpiryStatus.of(expiry, today));
    }

    /** For example "12 day(s) left" or "expired 5 day(s) ago". */
    public String timeLeft() {
        if (expiry == null) {
            return "not recorded";
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), expiry);
        return days < 0 ? "expired " + -days + " day(s) ago" : days == 0 ? "expires today" : days + " day(s) left";
    }
}
