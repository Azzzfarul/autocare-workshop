package rs.milutinovic.carservice.vehicle;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * When the next service is due: every 10,000 km or 6 months, whichever comes first.
 *
 * @param dueDate   the predicted date
 * @param dueKm     the odometer value at which service is due, or null without any reading
 * @param kmPerDay  average use, or null when there is not enough data to work it out
 * @param byMileage true if distance decides the date, false if the 6 months do
 */
public record ServicePrediction(LocalDate dueDate, Integer dueKm, Double kmPerDay, boolean byMileage) {

    static final int INTERVAL_KM = 10_000;
    static final int INTERVAL_MONTHS = 6;

    /**
     * Counts from the last service. Without one it counts from the first reading, and without any reading from
     * the day the vehicle was registered with us.
     *
     * @param readings oldest first
     */
    static ServicePrediction of(List<MileageReading> readings, LocalDate registeredOn) {
        if (readings.isEmpty()) {
            return new ServicePrediction(registeredOn.plusMonths(INTERVAL_MONTHS), null, null, false);
        }
        MileageReading first = readings.get(0);
        MileageReading last = readings.get(readings.size() - 1);
        MileageReading start = readings.stream().filter(MileageReading::isService).reduce((a, b) -> b).orElse(first);
        LocalDate dueByTime = start.getDate().plusMonths(INTERVAL_MONTHS);
        int dueKm = start.getKm() + INTERVAL_KM;

        long days = ChronoUnit.DAYS.between(first.getDate(), last.getDate());
        int distance = last.getKm() - first.getKm();
        if (days == 0 || distance == 0) {
            return new ServicePrediction(dueByTime, dueKm, null, false);
        }
        double kmPerDay = (double) distance / days;
        long daysToGo = Math.max(0, (long) Math.ceil((dueKm - last.getKm()) / kmPerDay));
        LocalDate dueByMileage = last.getDate().plusDays(daysToGo);
        boolean byMileage = dueByMileage.isBefore(dueByTime);
        return new ServicePrediction(byMileage ? dueByMileage : dueByTime, dueKm, kmPerDay, byMileage);
    }

    public boolean overdue() {
        return dueDate.isBefore(LocalDate.now());
    }
}
