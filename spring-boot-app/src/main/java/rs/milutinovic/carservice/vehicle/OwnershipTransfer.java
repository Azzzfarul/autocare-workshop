package rs.milutinovic.carservice.vehicle;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import rs.milutinovic.carservice.customer.Customer;

import java.time.Instant;
import java.time.LocalDate;

/**
 * One change of owner. The legal transfer happens at JPJ; this is our record of the result. Never edited or deleted.
 */
@Entity
@Table(name = "ownership_transfer")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OwnershipTransfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_customer_id", nullable = false)
    private Customer fromCustomer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_customer_id", nullable = false)
    private Customer toCustomer;

    @Column(name = "jpj_reference", nullable = false, length = 50)
    private String jpjReference;

    @Column(name = "transfer_date", nullable = false)
    private LocalDate transferDate;

    /** Login email of the staff member who recorded it. */
    @Column(name = "recorded_by", nullable = false, length = 120)
    private String recordedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}
