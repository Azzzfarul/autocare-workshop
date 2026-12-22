package rs.milutinovic.carservice.vehicle;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OwnershipTransferRepository extends JpaRepository<OwnershipTransfer, Long> {

    List<OwnershipTransfer> findByVehicleIdOrderByIdDesc(Long vehicleId);
}
