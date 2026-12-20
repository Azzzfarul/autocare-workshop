package com.autocare.osgi.inventory.api;

import java.math.BigDecimal;
import java.time.Instant;

/** A part used on a work order, with the selling price at the time of use. */
public record PartUsage(String workOrderRef, String partNumber, int quantity, BigDecimal unitPrice, Instant usedAt) {

    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
