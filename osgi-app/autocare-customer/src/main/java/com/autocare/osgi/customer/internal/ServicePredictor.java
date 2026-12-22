package com.autocare.osgi.customer.internal;

import com.autocare.osgi.customer.api.MileageReading;
import com.autocare.osgi.customer.api.ServicePrediction;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Same calculation as the Spring Boot version. */
final class ServicePredictor {

    private static final int INTERVAL_KM = 10_000;
    private static final int INTERVAL_MONTHS = 6;

    private ServicePredictor() {
    }

    /**
     * Counts from the last service. Without one it counts from the first reading, and without any reading from
     * the day the vehicle was registered with us.
     *
     * @param readings oldest first
     */
    static ServicePrediction predict(List<MileageReading> readings, LocalDate registeredOn) {
        if (readings.isEmpty()) {
            return new ServicePrediction(registeredOn.plusMonths(INTERVAL_MONTHS), null, null, false);
        }
        MileageReading first = readings.get(0);
        MileageReading last = readings.get(readings.size() - 1);
        MileageReading start = readings.stream().filter(MileageReading::serviced).reduce((a, b) -> b).orElse(first);
        LocalDate dueByTime = start.date().plusMonths(INTERVAL_MONTHS);
        int dueKm = start.km() + INTERVAL_KM;

        // pace over all readings, not since the last service: right after a service there would be nothing to measure
        long days = ChronoUnit.DAYS.between(first.date(), last.date());
        int distance = last.km() - first.km();
        if (days == 0 || distance == 0) {
            return new ServicePrediction(dueByTime, dueKm, null, false);
        }
        double kmPerDay = (double) distance / days;
        long daysToGo = Math.max(0, (long) Math.ceil((dueKm - last.km()) / kmPerDay));
        LocalDate dueByMileage = last.date().plusDays(daysToGo);
        boolean byMileage = dueByMileage.isBefore(dueByTime);
        return new ServicePrediction(byMileage ? dueByMileage : dueByTime, dueKm, kmPerDay, byMileage);
    }
}
