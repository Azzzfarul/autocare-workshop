package rs.milutinovic.carservice.workorder.dto;

import jakarta.validation.constraints.NotNull;

public record AssignMechanicRequest(@NotNull Long mechanicId) {
}
