package com.autocare.osgi.customer.api;

import java.time.LocalDate;

/**
 * One owner change after a JPJ transfer.
 *
 * @param workOrdersChecked false when the work order module was not running, so open work orders could not be checked
 */
public record OwnershipTransfer(String plate, String fromOwner, String toOwner, LocalDate date, String jpjReference,
                                String recordedBy, boolean workOrdersChecked) {
}
