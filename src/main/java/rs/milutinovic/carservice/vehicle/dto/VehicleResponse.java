package rs.milutinovic.carservice.vehicle.dto;

import rs.milutinovic.carservice.vehicle.Vehicle;

import java.time.Instant;

public record VehicleResponse(
        Long id,
        Long customerId,
        String customerName,
        String make,
        String model,
        Integer year,
        String vin,
        String licensePlate,
        Instant createdAt
) {
    public static VehicleResponse from(Vehicle v) {
        return new VehicleResponse(
                v.getId(),
                v.getCustomer().getId(),
                v.getCustomer().getFirstName() + " " + v.getCustomer().getLastName(),
                v.getMake(),
                v.getModel(),
                v.getYear(),
                v.getVin(),
                v.getLicensePlate(),
                v.getCreatedAt()
        );
    }
}
