package rs.milutinovic.carservice.workorder;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select w from WorkOrder w where w.id = :id")
    java.util.Optional<WorkOrder> lockById(@org.springframework.data.repository.query.Param("id") Long id);

    long countByMechanicIdAndStatusNotIn(Long mechanicId, java.util.Collection<WorkOrderStatus> statuses);

    Page<WorkOrder> findByStatus(WorkOrderStatus status, Pageable pageable);

    Page<WorkOrder> findByVehicleId(Long vehicleId, Pageable pageable);

    Page<WorkOrder> findByMechanicId(Long mechanicId, Pageable pageable);
}
