package rs.milutinovic.carservice.inventory;

/**
 * A part that has fallen to or below its reorder level.
 *
 * @param onOrder           units already on open purchase orders (so the alert can say "already ordered")
 * @param suggestedQuantity how many to order now: the part's reorder quantity, or enough to get back above
 *                          the reorder level, minus what is already on order
 */
public record LowStockAlert(Part part, int onOrder, int suggestedQuantity) {

    public boolean alreadyCovered() {
        return suggestedQuantity == 0;
    }

    public String severity() {
        return part.isOutOfStock() ? "OUT OF STOCK" : "LOW";
    }
}
