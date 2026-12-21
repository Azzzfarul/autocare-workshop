package rs.milutinovic.carservice.vehicle;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MileageReadingRepository extends JpaRepository<MileageReading, Long> {

    /** Oldest first. Two readings on the same day are ordered by distance. */
    List<MileageReading> findByVehicleIdOrderByDateAscKmAsc(Long vehicleId);
}
