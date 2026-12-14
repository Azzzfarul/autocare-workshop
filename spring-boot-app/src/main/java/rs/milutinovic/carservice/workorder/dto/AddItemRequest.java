package rs.milutinovic.carservice.workorder.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddItemRequest(
        @NotNull Long serviceTypeId,
        @NotNull @Min(1) Integer quantity
) {
}
