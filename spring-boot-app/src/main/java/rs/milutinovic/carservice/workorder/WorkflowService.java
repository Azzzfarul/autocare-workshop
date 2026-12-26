package rs.milutinovic.carservice.workorder;

import autocare.workflow.Workflow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.*;
import rs.milutinovic.carservice.mechanic.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.function.Consumer;

@Service @RequiredArgsConstructor @Transactional
public class WorkflowService {
    private final WorkOrderRepository orders;
    private final MechanicRepository mechanics;
    private WorkOrder locked(long id) { return orders.lockById(id).orElseThrow(() -> new ResourceNotFoundException("WorkOrder", id)); }
    private WorkOrder mutate(long id, Consumer<Workflow> operation) {
        WorkOrder order = locked(id); Workflow workflow = order.getWorkflow();
        try { operation.accept(workflow); }
        catch (IllegalStateException ex) { throw new InvalidStateException(ex.getMessage()); }
        order.applyWorkflow(workflow); return order;
    }
    public WorkOrder quote(long id, String diagnosis, BigDecimal amount, Specialization specialization) {
        if (locked(id).getItems().isEmpty()) throw new InvalidStateException("Add at least one service item before submitting a quotation");
        return mutate(id, w -> w.quote(diagnosis, amount, specialization == null ? null : specialization.name()));
    }
    public WorkOrder decide(long id, long customerId, boolean accepted) {
        WorkOrder order = locked(id);
        return mutate(id, w -> w.decide(customerId, order.getVehicle().getCustomer().getId(), accepted));
    }
    public WorkOrder autoAssign(long id) {
        WorkOrder order = locked(id);
        // Lock every candidate in stable ID order: concurrent allocation requests
        // cannot both select against an obsolete workload snapshot.
        var candidates = mechanics.lockAllActive().stream().map(m -> new Workflow.Candidate(m.getId(),
            m.getSpecialization().name(), m.isActive(), orders.countByMechanicIdAndStatusNotIn(m.getId(),
            java.util.List.of(WorkOrderStatus.COMPLETED, WorkOrderStatus.CANCELLED))
            - (order.getMechanic() != null && order.getMechanic().getId().equals(m.getId()) ? 1 : 0))).toList();
        WorkOrder result = mutate(id, w -> w.autoAssign(candidates));
        result.setMechanic(mechanics.findById(result.getWorkflow().getMechanicId()).orElseThrow()); return result;
    }
    public WorkOrder clock(long id, long mechanicId, boolean start) {
        return mutate(id, w -> { if (start) w.clockIn(mechanicId, Instant.now()); else w.clockOut(mechanicId, Instant.now()); });
    }
    public WorkOrder quality(long id, long inspectorId, boolean passed, String notes) {
        Mechanic inspector = mechanics.findById(inspectorId).orElseThrow(() -> new ResourceNotFoundException("Mechanic", inspectorId));
        return mutate(id, w -> w.inspect(inspectorId, inspector.isActive(), passed, notes));
    }
}
