package rs.milutinovic.carservice.mechanic;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import rs.milutinovic.carservice.mechanic.dto.MechanicRequest;
import rs.milutinovic.carservice.mechanic.dto.MechanicResponse;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/mechanics")
@RequiredArgsConstructor
@Tag(name = "Mechanics")
public class MechanicController {

    private final MechanicService mechanicService;

    @PostMapping
    public ResponseEntity<MechanicResponse> create(@Valid @RequestBody MechanicRequest request) {
        Mechanic created = mechanicService.create(request);
        return ResponseEntity.created(URI.create("/api/mechanics/" + created.getId()))
                .body(MechanicResponse.from(created));
    }

    @GetMapping("/{id}")
    public MechanicResponse getById(@PathVariable Long id) {
        return MechanicResponse.from(mechanicService.getById(id));
    }

    @GetMapping
    public Page<MechanicResponse> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return mechanicService.list(pageable).map(MechanicResponse::from);
    }

    @GetMapping("/active")
    public List<MechanicResponse> listActive() {
        return mechanicService.listActive().stream().map(MechanicResponse::from).toList();
    }

    @PutMapping("/{id}")
    public MechanicResponse update(@PathVariable Long id, @Valid @RequestBody MechanicRequest request) {
        return MechanicResponse.from(mechanicService.update(id, request));
    }
}
