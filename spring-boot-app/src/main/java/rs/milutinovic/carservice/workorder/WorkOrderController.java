package rs.milutinovic.carservice.workorder;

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
import rs.milutinovic.carservice.workorder.dto.*;

import java.net.URI;

@RestController
@RequestMapping("/api/work-orders")
@RequiredArgsConstructor
@Tag(name = "Work Orders", description = "Quotation approval, mechanic allocation, time tracking and independent QC")
public class WorkOrderController {

    private final WorkOrderService workOrderService;
    private final WorkflowActors actors;

    @PostMapping
    @Operation(summary = "Open a work order", description = "Created in RECEIVED status.")
    public ResponseEntity<WorkOrderResponse> create(@Valid @RequestBody CreateWorkOrderRequest request) {
        WorkOrder created = workOrderService.create(request);
        return ResponseEntity.created(URI.create("/api/work-orders/" + created.getId()))
                .body(WorkOrderResponse.from(created));
    }

    @GetMapping("/{id}")
    public WorkOrderResponse getById(@PathVariable Long id, java.security.Principal principal) {
        WorkOrder order = workOrderService.getById(id);
        actors.requireVisible(order, principal);
        return WorkOrderResponse.from(order);
    }

    @GetMapping
    public Page<WorkOrderResponse> list(@RequestParam(required = false) WorkOrderStatus status,
                                         @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return workOrderService.list(status, pageable).map(WorkOrderResponse::from);
    }

    @PostMapping("/{id}/mechanic")
    @Operation(summary = "Assign a mechanic", description = "422 if the mechanic is inactive or the work order is already terminal.")
    public WorkOrderResponse assignMechanic(@PathVariable Long id, @Valid @RequestBody AssignMechanicRequest request) {
        return WorkOrderResponse.from(workOrderService.assignMechanic(id, request.mechanicId()));
    }

    @PostMapping("/{id}/items")
    @Operation(summary = "Add a service item", description = "Snapshots the service's current catalog price onto the line item.")
    public WorkOrderResponse addItem(@PathVariable Long id, @Valid @RequestBody AddItemRequest request) {
        return WorkOrderResponse.from(workOrderService.addItem(id, request));
    }

    @DeleteMapping("/{id}/items/{itemId}")
    public WorkOrderResponse removeItem(@PathVariable Long id, @PathVariable Long itemId) {
        return WorkOrderResponse.from(workOrderService.removeItem(id, itemId));
    }

    @PostMapping("/{id}/status")
    @Operation(summary = "Advance the status state machine",
            description = "Approval and assignment are required before IN_PROGRESS; COMPLETED requires independent quality-check action.")
    public WorkOrderResponse changeStatus(@PathVariable Long id, @Valid @RequestBody ChangeStatusRequest request, java.security.Principal principal) {
        if (request.status() == WorkOrderStatus.QUALITY_CHECK) actors.requireAssigned(workOrderService.getById(id), principal);
        return WorkOrderResponse.from(workOrderService.changeStatus(id, request.status()));
    }
}
