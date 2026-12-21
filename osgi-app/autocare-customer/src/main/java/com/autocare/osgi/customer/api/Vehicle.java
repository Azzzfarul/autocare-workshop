package com.autocare.osgi.customer.api;

import java.time.LocalDate;

/**
 * A vehicle on file, identified by its plate. The expiry dates are null until staff record them.
 */
public record Vehicle(String plate, long ownerId, String make, String model, int year, String vin,
                      LocalDate registeredOn, LocalDate roadTaxExpiry, LocalDate insuranceExpiry) {
}
