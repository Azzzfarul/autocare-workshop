package com.autocare.osgi.customer.api;

import java.time.LocalDate;

/** One line of the mileage log. {@code serviced} is true when the vehicle was serviced at this reading. */
public record MileageReading(int km, LocalDate date, String note, boolean serviced) {
}
