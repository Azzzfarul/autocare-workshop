package rs.milutinovic.carservice.mechanic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MechanicRepository extends JpaRepository<Mechanic, Long> {

    List<Mechanic> findByActiveTrue();
}
