package rs.milutinovic.carservice.account;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByEmailIgnoreCase(String email);

    Optional<UserAccount> findByCustomerId(Long customerId);

    boolean existsByCustomerId(Long customerId);
}
