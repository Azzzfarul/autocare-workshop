package rs.milutinovic.carservice.servicecatalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ServiceTypeRepository extends JpaRepository<ServiceType, Long> {

    boolean existsByCodeIgnoreCase(String code);

    Optional<ServiceType> findByCodeIgnoreCase(String code);
}
