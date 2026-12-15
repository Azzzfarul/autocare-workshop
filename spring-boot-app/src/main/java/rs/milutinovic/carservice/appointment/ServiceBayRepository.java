package rs.milutinovic.carservice.appointment;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ServiceBayRepository extends JpaRepository<ServiceBay, Long> {
    List<ServiceBay> findByActiveTrue();
}