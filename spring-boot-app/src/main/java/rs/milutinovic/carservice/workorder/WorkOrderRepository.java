package rs.milutinovic.carservice.workorder;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {

    Page<WorkOrder> findByStatus(WorkOrderStatus status, Pageable pageable);

    Page<WorkOrder> findByVehicleId(Long vehicleId, Pageable pageable);

    Page<WorkOrder> findByMechanicId(Long mechanicId, Pageable pageable);
}
