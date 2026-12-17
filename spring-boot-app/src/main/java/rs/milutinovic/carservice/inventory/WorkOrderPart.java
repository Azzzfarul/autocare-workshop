package rs.milutinovic.carservice.inventory;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import rs.milutinovic.carservice.workorder.WorkOrder;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Parts used on a work order. Module 4 (new).
 *
 * <p>Kept in the inventory module instead of changing Module 3's WorkOrder entity: inventory only
 * needs to <em>refer</em> to a work order, so the work order component stays unchanged.
 * The selling price is copied at the time of use so later price changes don't alter old jobs.
 */
@Entity
@Table(name = "work_order_part")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkOrderPart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "part_id", nullable = false)
    private Part part;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "used_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant usedAt = Instant.now();

    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
