package rs.milutinovic.carservice.workorder.dto;

import rs.milutinovic.carservice.workorder.WorkOrder;
import rs.milutinovic.carservice.workorder.WorkOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record WorkOrderResponse(
        Long id,
        Long vehicleId,
        String vehiclePlate,
        Long mechanicId,
        String mechanicName,
        WorkOrderStatus status,
        String notes,
        Instant createdAt,
        Instant startedAt,
        Instant completedAt,
        List<WorkOrderItemResponse> items,
        BigDecimal runningTotal,
        autocare.workflow.Workflow workflow
) {
    public static WorkOrderResponse from(WorkOrder wo) {
        List<WorkOrderItemResponse> items = wo.getItems().stream().map(WorkOrderItemResponse::from).toList();
        BigDecimal total = items.stream().map(WorkOrderItemResponse::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        return new WorkOrderResponse(
                wo.getId(),
                wo.getVehicle().getId(),
                wo.getVehicle().getLicensePlate(),
                wo.getMechanic() != null ? wo.getMechanic().getId() : null,
                wo.getMechanic() != null ? wo.getMechanic().getFirstName() + " " + wo.getMechanic().getLastName() : null,
                wo.getStatus(),
                wo.getNotes(),
                wo.getCreatedAt(),
                wo.getStartedAt(),
                wo.getCompletedAt(),
                items,
                total,
                wo.getWorkflow()
        );
    }
}
