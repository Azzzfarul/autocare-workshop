package rs.milutinovic.carservice.inventory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findByPartIdOrderByIdDesc(Long partId);

    List<StockMovement> findTop15ByOrderByIdDesc();
}
