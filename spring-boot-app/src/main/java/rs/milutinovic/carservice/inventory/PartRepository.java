package rs.milutinovic.carservice.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PartRepository extends JpaRepository<Part, Long> {

    boolean existsByPartNumberIgnoreCase(String partNumber);

    List<Part> findAllByOrderByPartNumberAsc();

    @Query("select p from Part p where p.quantityOnHand <= p.reorderLevel order by p.quantityOnHand asc")
    List<Part> findLowStock();
}
