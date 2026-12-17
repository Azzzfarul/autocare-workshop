package rs.milutinovic.carservice.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    List<PurchaseOrder> findAllByOrderByIdDesc();

    List<PurchaseOrder> findBySupplierIdAndStatus(Long supplierId, PurchaseOrderStatus status);

    long countByStatusIn(Collection<PurchaseOrderStatus> statuses);

    /** Units of a part still to arrive on ORDERED / PARTIALLY_RECEIVED purchase orders. */
    @Query("select coalesce(sum(l.quantityOrdered - l.quantityReceived), 0) from PurchaseOrderLine l "
            + "where l.part.id = :partId and l.purchaseOrder.status in :statuses")
    int sumOutstanding(@Param("partId") Long partId, @Param("statuses") Collection<PurchaseOrderStatus> statuses);
}
