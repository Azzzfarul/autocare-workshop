package rs.milutinovic.carservice.workorder;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import rs.milutinovic.carservice.mechanic.Specialization;
import rs.milutinovic.carservice.workorder.dto.WorkOrderResponse;

@RestController @RequiredArgsConstructor @RequestMapping("/api/work-orders/{id}")
public class WorkflowController {
    private final WorkflowService workflow;
    private final WorkOrderService orders;
    private final WorkflowActors actors;
    public record Quote(@NotBlank @Size(max=2000) String diagnosis,@NotNull @DecimalMin("0.01") @Digits(integer=8,fraction=2) BigDecimal amount,@NotNull Specialization specialization) {}
    public record Decision(@NotNull @Positive Long customerId,@NotNull Boolean accepted) {}
    public record Clock(@NotNull @Positive Long mechanicId) {}
    public record Quality(@NotNull @Positive Long inspectorId,@NotNull Boolean passed,@NotBlank @Size(max=1000) String notes) {}
    @PostMapping("/quotation") public WorkOrderResponse quote(@PathVariable long id,@Valid @RequestBody Quote r,Principal p) {
        actors.requireStaff(p);return WorkOrderResponse.from(workflow.quote(id,r.diagnosis(),r.amount(),r.specialization()));
    }
    @PostMapping("/approval") public WorkOrderResponse decide(@PathVariable long id,@Valid @RequestBody Decision r,Principal p) {
        long owner=actors.owner(p);same(owner,r.customerId());return WorkOrderResponse.from(workflow.decide(id,owner,r.accepted()));
    }
    @PostMapping("/auto-assign") public WorkOrderResponse assign(@PathVariable long id,Principal p) {
        actors.requireStaff(p);return WorkOrderResponse.from(workflow.autoAssign(id));
    }
    @PostMapping("/clock-in") public WorkOrderResponse clockIn(@PathVariable long id,@Valid @RequestBody Clock r,Principal p) {return clock(id,r,p,true);}
    @PostMapping("/clock-out") public WorkOrderResponse clockOut(@PathVariable long id,@Valid @RequestBody Clock r,Principal p) {return clock(id,r,p,false);}
    private WorkOrderResponse clock(long id,Clock r,Principal p,boolean start) {
        long mechanic=actors.mechanic(p,false).getMechanic().getId();same(mechanic,r.mechanicId());return WorkOrderResponse.from(workflow.clock(id,mechanic,start));
    }
    @PostMapping("/submit-quality") public WorkOrderResponse submit(@PathVariable long id,Principal p) {
        actors.requireAssigned(orders.getById(id),p);return WorkOrderResponse.from(orders.changeStatus(id,WorkOrderStatus.QUALITY_CHECK));
    }
    @PostMapping("/quality-check") public WorkOrderResponse quality(@PathVariable long id,@Valid @RequestBody Quality r,Principal p) {
        long inspector=actors.mechanic(p,true).getMechanic().getId();same(inspector,r.inspectorId());return WorkOrderResponse.from(workflow.quality(id,inspector,r.passed(),r.notes()));
    }
    private static void same(long actual,long requested) {if(actual!=requested) throw new AccessDeniedException("Actor ID does not match the authenticated account");}
}
