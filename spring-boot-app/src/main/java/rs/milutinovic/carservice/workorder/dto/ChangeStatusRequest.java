package rs.milutinovic.carservice.workorder.dto;

import jakarta.validation.constraints.NotNull;
import rs.milutinovic.carservice.workorder.WorkOrderStatus;

public record ChangeStatusRequest(@NotNull WorkOrderStatus status) {
}
