package rs.milutinovic.carservice.customer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    boolean existsByEmailIgnoreCase(String email);

    Optional<Customer> findByEmailIgnoreCase(String email);

    @Query("""
            select c from Customer c
            where lower(concat(c.firstName, ' ', c.lastName)) like lower(concat('%', :text, '%'))
               or lower(c.email) like lower(concat('%', :text, '%'))
               or c.phone like concat('%', :text, '%')
               or exists (select 1 from Vehicle v
                          where v.customer = c and lower(v.licensePlate) like lower(concat('%', :text, '%')))
            """)
    Page<Customer> search(String text, Pageable pageable);
}
