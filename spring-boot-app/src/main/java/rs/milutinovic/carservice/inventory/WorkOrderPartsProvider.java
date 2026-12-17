package rs.milutinovic.carservice.inventory;

import java.math.BigDecimal;
import java.util.List;

/**
 * Provided interface of the inventory component for other modules.
 *
 * <p>Module 5 (Billing) needs the parts used on a work order to put them on the invoice. It should depend on
 * this interface only, not on the inventory entities' repositories, so the inventory component can change
 * how it stores usage without breaking billing.
 */
public interface WorkOrderPartsProvider {

    /** Parts used on the work order, with the selling price copied at the time of use. */
    List<WorkOrderPart> partsUsedOn(Long workOrderId);

    /** Sum of quantity x unit price for all parts used on the work order. */
    BigDecimal partsTotal(Long workOrderId);
}
