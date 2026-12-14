package rs.milutinovic.carservice.servicecatalog;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import rs.milutinovic.carservice.servicecatalog.dto.ServiceTypeRequest;
import rs.milutinovic.carservice.servicecatalog.dto.ServiceTypeResponse;

import java.net.URI;

@RestController
@RequestMapping("/api/service-types")
@RequiredArgsConstructor
@Tag(name = "Service Catalog")
public class ServiceTypeController {

    private final ServiceTypeService serviceTypeService;

    @PostMapping
    public ResponseEntity<ServiceTypeResponse> create(@Valid @RequestBody ServiceTypeRequest request) {
        ServiceType created = serviceTypeService.create(request);
        return ResponseEntity.created(URI.create("/api/service-types/" + created.getId()))
                .body(ServiceTypeResponse.from(created));
    }

    @GetMapping("/{id}")
    public ServiceTypeResponse getById(@PathVariable Long id) {
        return ServiceTypeResponse.from(serviceTypeService.getById(id));
    }

    @GetMapping
    public Page<ServiceTypeResponse> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return serviceTypeService.list(pageable).map(ServiceTypeResponse::from);
    }

    @PutMapping("/{id}")
    public ServiceTypeResponse update(@PathVariable Long id, @Valid @RequestBody ServiceTypeRequest request) {
        return ServiceTypeResponse.from(serviceTypeService.update(id, request));
    }
}
