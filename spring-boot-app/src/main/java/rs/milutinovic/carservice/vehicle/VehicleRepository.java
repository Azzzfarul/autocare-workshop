package rs.milutinovic.carservice.vehicle;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Vehicle> findWithLockById(Long id);

    boolean existsByCustomerId(Long customerId);

    boolean existsByVinIgnoreCase(String vin);

    Page<Vehicle> findByCustomerId(Long customerId, Pageable pageable);

    Optional<Vehicle> findByVinIgnoreCase(String vin);

    Optional<Vehicle> findByLicensePlateIgnoreCase(String licensePlate);

    @EntityGraph(attributePaths = "customer")
    @Query("""
            select v from Vehicle v
            where lower(v.licensePlate) like lower(concat('%', :text, '%'))
               or lower(v.vin) like lower(concat('%', :text, '%'))
               or lower(concat(v.make, ' ', v.model)) like lower(concat('%', :text, '%'))
               or lower(concat(v.customer.firstName, ' ', v.customer.lastName)) like lower(concat('%', :text, '%'))
            """)
    Page<Vehicle> search(String text, Pageable pageable);

    @EntityGraph(attributePaths = "customer")
    List<Vehicle> findByRoadTaxExpiryLessThanEqualOrInsuranceExpiryLessThanEqual(LocalDate roadTax, LocalDate insurance);
}
