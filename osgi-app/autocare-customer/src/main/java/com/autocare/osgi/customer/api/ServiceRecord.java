package com.autocare.osgi.customer.api;

import java.time.LocalDate;

/** One past or current workshop job, as shown to the customer. */
public record ServiceRecord(String workOrderNumber, LocalDate date, String description, String status) {
}
