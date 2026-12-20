package rs.milutinovic.carservice.inventory;

/**
 * DRAFT -> ORDERED -> PARTIALLY_RECEIVED -> RECEIVED.
 * DRAFT or ORDERED (nothing received yet) can be CANCELLED.
 */
public enum PurchaseOrderStatus {
    DRAFT,
    ORDERED,
    PARTIALLY_RECEIVED,
    RECEIVED,
    CANCELLED;

    public boolean isOpen() {
        return this == ORDERED || this == PARTIALLY_RECEIVED;
    }
}
