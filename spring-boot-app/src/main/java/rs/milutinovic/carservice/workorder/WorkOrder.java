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

    @PrePersist
    void initialiseWorkflow() {
        if (workflowState == null && status == WorkOrderStatus.RECEIVED) workflowState = WorkflowJson.write(new autocare.workflow.Workflow());
    }

    @Version
    private Long version;

    @Column(name = "workflow_state", columnDefinition = "LONGTEXT")
    private String workflowState;

    @Transient
    public autocare.workflow.Workflow getWorkflow() { return workflowState == null ? autocare.workflow.Workflow.legacy(status.name(), mechanic == null ? null : mechanic.getId()) : WorkflowJson.read(workflowState); }

    public void applyWorkflow(autocare.workflow.Workflow workflow) {
        WorkOrderStatus next = WorkOrderStatus.valueOf(workflow.getStage());
        if (next == WorkOrderStatus.IN_PROGRESS && startedAt == null) startedAt = Instant.now();
        if (next == WorkOrderStatus.COMPLETED) completedAt = Instant.now();
        workflowState = WorkflowJson.write(workflow);
        status = next;
        if (workflow.getMechanicId() == null) mechanic = null;
    }

    public void assign(rs.milutinovic.carservice.mechanic.Mechanic assigned) {
        var workflow = getWorkflow();
        if (!assigned.isActive()) throw new InvalidStateException("Mechanic is not active");
        if (workflow.getSpecialization() != null && !workflow.getSpecialization().equals(assigned.getSpecialization().name()))
            throw new InvalidStateException("Mechanic specialization does not match quotation");
        try { workflow.assign(assigned.getId()); }
        catch (IllegalStateException ex) { throw new InvalidStateException(ex.getMessage()); }
        applyWorkflow(workflow); mechanic = assigned;
    }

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
        var workflow = getWorkflow();
        try {
            if (target == WorkOrderStatus.IN_PROGRESS && status == WorkOrderStatus.AWAITING_APPROVAL) {
                if (mechanic == null || !mechanic.isActive()) throw new InvalidStateException("An active mechanic must be assigned");
                workflow.start();
            } else if (target == WorkOrderStatus.QUALITY_CHECK) workflow.submitQuality(items.size());
            else if (target == WorkOrderStatus.CANCELLED) workflow.cancel();
            else throw new InvalidStateException("Use quotation or quality-check action; direct status changes cannot bypass approvals");
        } catch (IllegalStateException ex) { throw new InvalidStateException(ex.getMessage()); }
        applyWorkflow(workflow);
    }

    private void requireModifiable(String action) {
        if (status != WorkOrderStatus.RECEIVED) {
            throw new InvalidStateException("Cannot " + action + " work order " + id + " in status " + status);
        }
    }
}
