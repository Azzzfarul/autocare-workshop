package rs.milutinovic.carservice.mechanic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import rs.milutinovic.carservice.mechanic.Specialization;

public record MechanicRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotNull Specialization specialization,
        boolean active
) {
}
