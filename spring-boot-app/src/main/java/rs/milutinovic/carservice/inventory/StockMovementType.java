package rs.milutinovic.carservice.inventory;

/** Why the stock of a part changed. Every change is recorded so the stock level can be audited. */
public enum StockMovementType {
    /** Opening stock when a part is added to the catalogue. */
    OPENING,
    /** Units arrived from a supplier against a purchase order. */
    GOODS_RECEIVED,
    /** Units used on a work order (stock goes down). */
    WORK_ORDER_USAGE,
    /** Unused units returned from a work order (stock goes up). */
    WORK_ORDER_RETURN
}
