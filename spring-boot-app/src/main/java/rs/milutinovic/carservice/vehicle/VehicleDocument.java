package rs.milutinovic.carservice.vehicle;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** A document that has to be renewed regularly. */
@Getter
@RequiredArgsConstructor
public enum VehicleDocument {
    ROAD_TAX("Road tax"),
    INSURANCE("Insurance");

    private final String label;
}
