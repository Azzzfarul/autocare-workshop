package rs.milutinovic.carservice.workorder;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.mechanic.Mechanic;
import rs.milutinovic.carservice.vehicle.Vehicle;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "work_order")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mechanic_id")
    private Mechanic mechanic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private WorkOrderStatus status = WorkOrderStatus.RECEIVED;

    @Column(length = 1000)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @OneToMany(mappedBy = "workOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<WorkOrderItem> items = new ArrayList<>();

    public void addItem(WorkOrderItem item) {
        requireModifiable("add items to");
        item.setWorkOrder(this);
        items.add(item);
    }

    public void removeItem(WorkOrderItem item) {
        requireModifiable("remove items from");
        items.remove(item);
        item.setWorkOrder(null);
    }

    /**
     * Validates the transition against {@link WorkOrderStatus#canTransitionTo}
     * and stamps the relevant timestamp, keeping the status machine in one place
     * instead of scattered checks across the service layer.
     */
    public void transitionTo(WorkOrderStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new InvalidStateException(
                    "Cannot move work order " + id + " from " + status + " to " + target);
        }
        if (target == WorkOrderStatus.IN_PROGRESS) {
            if (mechanic == null) {
                throw new InvalidStateException("A mechanic must be assigned before starting work order " + id);
            }
            startedAt = Instant.now();
        } else if (target == WorkOrderStatus.COMPLETED) {
            if (items.isEmpty()) {
                throw new InvalidStateException("Cannot complete work order " + id + " with no service items");
            }
            completedAt = Instant.now();
        }
        status = target;
    }

    private void requireModifiable(String action) {
        if (status.isTerminal()) {
            throw new InvalidStateException("Cannot " + action + " work order " + id + " in status " + status);
        }
    }
}
