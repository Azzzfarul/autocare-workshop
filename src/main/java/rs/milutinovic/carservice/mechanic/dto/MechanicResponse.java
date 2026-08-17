package rs.milutinovic.carservice.mechanic.dto;

import rs.milutinovic.carservice.mechanic.Mechanic;
import rs.milutinovic.carservice.mechanic.Specialization;

public record MechanicResponse(
        Long id,
        String firstName,
        String lastName,
        Specialization specialization,
        boolean active
) {
    public static MechanicResponse from(Mechanic m) {
        return new MechanicResponse(m.getId(), m.getFirstName(), m.getLastName(), m.getSpecialization(), m.isActive());
    }
}
