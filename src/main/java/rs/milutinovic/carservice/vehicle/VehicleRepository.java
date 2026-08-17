package rs.milutinovic.carservice.vehicle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByCustomerId(Long customerId);

    boolean existsByVinIgnoreCase(String vin);

    Page<Vehicle> findByCustomerId(Long customerId, Pageable pageable);

    Optional<Vehicle> findByVinIgnoreCase(String vin);

    Optional<Vehicle> findByLicensePlateIgnoreCase(String licensePlate);
}
