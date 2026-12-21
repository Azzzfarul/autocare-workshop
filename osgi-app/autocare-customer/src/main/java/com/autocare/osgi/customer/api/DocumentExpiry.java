package com.autocare.osgi.customer.api;

import java.time.LocalDate;

/** Where one document of one vehicle stands today. {@code expiry} is null when nobody has recorded it yet. */
public record DocumentExpiry(String plate, VehicleDocument document, LocalDate expiry, ExpiryStatus status) {
}
