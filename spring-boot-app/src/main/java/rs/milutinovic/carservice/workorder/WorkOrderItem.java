package rs.milutinovic.carservice.workorder;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import rs.milutinovic.carservice.servicecatalog.ServiceType;

import java.math.BigDecimal;

@Entity
@Table(name = "work_order_item")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WorkOrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_type_id", nullable = false)
    private ServiceType serviceType;

    @Column(nullable = false)
    private Integer quantity;

    /** Price snapshot at the time the item was added, independent of later catalog price changes. */
    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "line_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal lineTotal;

    public static WorkOrderItem of(ServiceType serviceType, int quantity) {
        if (quantity < 1 || quantity > 100) throw new rs.milutinovic.carservice.common.exception.InvalidStateException("Quantity must be between 1 and 100");
        WorkOrderItem item = new WorkOrderItem();
        item.serviceType = serviceType;
        item.quantity = quantity;
        item.unitPrice = serviceType.getBasePrice();
        item.lineTotal = item.unitPrice.multiply(BigDecimal.valueOf(quantity));
        return item;
    }
}
