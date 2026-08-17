package rs.milutinovic.carservice.workorder.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateWorkOrderRequest(
        @NotNull Long vehicleId,
        @Size(max = 1000) String notes
) {
}
