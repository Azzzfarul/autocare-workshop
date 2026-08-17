package rs.milutinovic.carservice.vehicle.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record VehicleRequest(
        @NotNull Long customerId,
        @NotBlank String make,
        @NotBlank String model,
        @NotNull @Min(1950) @Max(2100) Integer year,
        @NotBlank @Pattern(regexp = "^[A-HJ-NPR-Z0-9]{17}$", message = "must be a valid 17-character VIN (no I, O, Q)")
        String vin,
        @NotBlank @Pattern(regexp = "^[A-Z0-9-]{4,15}$", message = "must be 4-15 uppercase letters, digits or hyphens")
        String licensePlate
) {
}
