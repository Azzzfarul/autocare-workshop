package rs.milutinovic.carservice.inventory;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.common.exception.DuplicateResourceException;
import rs.milutinovic.carservice.common.exception.InvalidStateException;
import rs.milutinovic.carservice.common.exception.ResourceNotFoundException;
import rs.milutinovic.carservice.inventory.dto.NewPartForm;
import rs.milutinovic.carservice.vehicle.Vehicle;
import rs.milutinovic.carservice.vehicle.VehicleRepository;

import java.util.List;

/**
 * USE CASE 1: Manage the parts catalogue with car-model compatibility.
 * Add parts, record which car models each part fits, and find the parts that fit a given vehicle.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PartCatalogService {

    private final PartRepository partRepository;
    private final SupplierRepository supplierRepository;
    private final StockMovementRepository movementRepository;
    private final VehicleRepository vehicleRepository;

    public List<Part> listParts() {
        return partRepository.findAllByOrderByPartNumberAsc();
    }

    public Part getPart(Long id) {
        return partRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Part", id));
    }

    public List<Supplier> listSuppliers() {
        return supplierRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public Part createPart(NewPartForm form) {
        String partNumber = form.partNumber().trim().toUpperCase();
        if (partRepository.existsByPartNumberIgnoreCase(partNumber)) {
            throw new DuplicateResourceException("Part number " + partNumber + " already exists");
        }
        if (form.sellingPrice().compareTo(form.unitCost()) < 0) {
            throw new InvalidStateException("Selling price cannot be lower than the unit cost");
        }
        Supplier supplier = null;
        if (form.preferredSupplierId() != null) {
            supplier = supplierRepository.findById(form.preferredSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier", form.preferredSupplierId()));
        }
        Part part = partRepository.save(Part.builder()
                .partNumber(partNumber)
                .name(form.name().trim())
                .category(form.category())
                .unitCost(form.unitCost())
                .sellingPrice(form.sellingPrice())
                .quantityOnHand(form.openingStock())
                .reorderLevel(form.reorderLevel())
                .reorderQuantity(form.reorderQuantity())
                .universal(form.isUniversal())
                .preferredSupplier(supplier)
                .build());
        if (form.openingStock() > 0) {
            movementRepository.save(StockMovement.builder()
                    .part(part)
                    .type(StockMovementType.OPENING)
                    .quantityChange(form.openingStock())
                    .balanceAfter(part.getQuantityOnHand())
                    .reference("Opening stock")
                    .build());
        }
        return part;
    }

    @Transactional
    public Part addCompatibility(Long partId, String make, String model, int yearFrom, int yearTo) {
        Part part = getPart(partId);
        if (make == null || make.isBlank() || model == null || model.isBlank()) {
            throw new InvalidStateException("Make and model are required");
        }
        if (yearFrom > yearTo) {
            throw new InvalidStateException("'Year from' must not be after 'year to'");
        }
        boolean overlaps = part.getCompatibilities().stream().anyMatch(c ->
                c.getMake().equalsIgnoreCase(make.trim())
                        && c.getModel().equalsIgnoreCase(model.trim())
                        && yearFrom <= c.getYearTo() && yearTo >= c.getYearFrom());
        if (overlaps) {
            throw new DuplicateResourceException(part.getPartNumber() + " already has a compatibility entry for "
                    + make.trim() + " " + model.trim() + " covering some of those years");
        }
        part.addCompatibility(PartCompatibility.builder()
                .make(make.trim())
                .model(model.trim())
                .yearFrom(yearFrom)
                .yearTo(yearTo)
                .build());
        return part;
    }

    @Transactional
    public Part removeCompatibility(Long partId, Long compatibilityId) {
        Part part = getPart(partId);
        if (!part.getCompatibilities().removeIf(c -> compatibilityId.equals(c.getId()))) {
            throw new ResourceNotFoundException("That compatibility entry no longer exists for " + part.getPartNumber());
        }
        return part;
    }

    /** Parts that fit this make/model/year, optionally only one category. */
    public List<Part> findCompatibleParts(String make, String model, int year, PartCategory category) {
        return partRepository.findAllByOrderByPartNumberAsc().stream()
                .filter(p -> category == null || p.getCategory() == category)
                .filter(p -> p.fits(make, model, year))
                .toList();
    }

    public List<Part> findCompatibleParts(Long vehicleId, PartCategory category) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", vehicleId));
        return findCompatibleParts(vehicle.getMake(), vehicle.getModel(), vehicle.getYear(), category);
    }
}
