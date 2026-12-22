package rs.milutinovic.carservice.inventory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkOrderPartRepository extends JpaRepository<WorkOrderPart, Long> {

    List<WorkOrderPart> findByWorkOrderIdOrderByIdAsc(Long workOrderId);
}
