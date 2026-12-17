package com.autocare.osgi.inventory.api;

import java.time.Instant;

/** One line of the stock ledger. {@code change} is positive for stock in and negative for stock out. */
public record StockMovement(String partNumber, String type, int change, int balanceAfter, String reference,
                            Instant at) {
}
