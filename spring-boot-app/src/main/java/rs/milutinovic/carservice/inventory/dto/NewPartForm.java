package rs.milutinovic.carservice.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import rs.milutinovic.carservice.inventory.PartCategory;

import java.math.BigDecimal;

/** Data needed to add a part to the catalogue (used by both the web form and the REST API). */
public record NewPartForm(
        @NotBlank String partNumber,
        @NotBlank String name,
        @NotNull PartCategory category,
        @NotNull @DecimalMin("0.00") BigDecimal unitCost,
        @NotNull @DecimalMin("0.00") BigDecimal sellingPrice,
        @NotNull @Min(0) Integer openingStock,
        @NotNull @Min(0) Integer reorderLevel,
        @NotNull @Min(1) Integer reorderQuantity,
        Boolean universal,
        Long preferredSupplierId) {

    /** An unticked checkbox is not sent by the browser at all, so a missing value means "not universal". */
    public boolean isUniversal() {
        return Boolean.TRUE.equals(universal);
    }
}
