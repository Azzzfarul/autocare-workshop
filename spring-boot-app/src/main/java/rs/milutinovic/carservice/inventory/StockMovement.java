package rs.milutinovic.carservice.inventory;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** One line of the stock ledger: which part, how many units in (+) or out (-), and why. Module 4 (new). */
@Entity
@Table(name = "stock_movement")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "part_id", nullable = false)
    private Part part;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StockMovementType type;

    /** Positive for stock in, negative for stock out. */
    @Column(name = "quantity_change", nullable = false)
    private Integer quantityChange;

    /** Stock on hand right after this movement. */
    @Column(name = "balance_after", nullable = false)
    private Integer balanceAfter;

    /** What caused it, for example "WO-12" or "PO-2026-0003". */
    @Column(length = 60)
    private String reference;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}
