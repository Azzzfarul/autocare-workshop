package com.autocare.osgi.customer.api;

import java.time.LocalDate;

/**
 * When the next service is due: every 10,000 km or 6 months, whichever comes first.
 *
 * @param dueDate   the predicted date
 * @param dueKm     the odometer value at which service is due, or null without any reading
 * @param kmPerDay  average use, or null when there is not enough data to work it out
 * @param byMileage true if distance decides the date, false if the 6 months do
 */
public record ServicePrediction(LocalDate dueDate, Integer dueKm, Double kmPerDay, boolean byMileage) {
}
