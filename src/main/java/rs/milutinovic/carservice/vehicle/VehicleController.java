package rs.milutinovic.carservice.vehicle;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import rs.milutinovic.carservice.vehicle.dto.VehicleRequest;
import rs.milutinovic.carservice.vehicle.dto.VehicleResponse;

import java.net.URI;

@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
@Tag(name = "Vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    @PostMapping
    @Operation(summary = "Register a vehicle", description = "409 on a duplicate VIN or license plate.")
    public ResponseEntity<VehicleResponse> create(@Valid @RequestBody VehicleRequest request) {
        Vehicle created = vehicleService.create(request);
        return ResponseEntity.created(URI.create("/api/vehicles/" + created.getId()))
                .body(VehicleResponse.from(created));
    }

    @GetMapping("/{id}")
    public VehicleResponse getById(@PathVariable Long id) {
        return VehicleResponse.from(vehicleService.getById(id));
    }

    @GetMapping
    public Page<VehicleResponse> list(@RequestParam(required = false) Long customerId,
                                       @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        Page<Vehicle> page = customerId != null
                ? vehicleService.listByCustomer(customerId, pageable)
                : vehicleService.list(pageable);
        return page.map(VehicleResponse::from);
    }

    @PutMapping("/{id}")
    public VehicleResponse update(@PathVariable Long id, @Valid @RequestBody VehicleRequest request) {
        return VehicleResponse.from(vehicleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        vehicleService.delete(id);
    }
}
