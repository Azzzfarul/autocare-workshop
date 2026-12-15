package rs.milutinovic.carservice.appointment;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface WalkInRepository extends JpaRepository<WalkInEntry, Long> {
    List<WalkInEntry> findAllByOrderByCheckInTimeAsc();
}