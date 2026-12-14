package rs.milutinovic.carservice.servicecatalog.dto;

import rs.milutinovic.carservice.servicecatalog.ServiceType;

import java.math.BigDecimal;

public record ServiceTypeResponse(
        Long id,
        String code,
        String name,
        String description,
        BigDecimal basePrice,
        Integer estimatedMinutes
) {
    public static ServiceTypeResponse from(ServiceType s) {
        return new ServiceTypeResponse(s.getId(), s.getCode(), s.getName(), s.getDescription(),
                s.getBasePrice(), s.getEstimatedMinutes());
    }
}
