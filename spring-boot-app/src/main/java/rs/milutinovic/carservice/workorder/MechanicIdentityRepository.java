package rs.milutinovic.carservice.workorder;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MechanicIdentityRepository extends JpaRepository<MechanicIdentity,Long> {
    Optional<MechanicIdentity> findByEmailIgnoreCase(String email);
}
