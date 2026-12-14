package rs.milutinovic.carservice.invoice;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    boolean existsByWorkOrderId(Long workOrderId);

    Optional<Invoice> findByWorkOrderId(Long workOrderId);
}
