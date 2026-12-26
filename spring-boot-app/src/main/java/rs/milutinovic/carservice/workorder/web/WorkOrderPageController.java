package rs.milutinovic.carservice.workorder.web;

import java.math.BigDecimal;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import rs.milutinovic.carservice.account.*;
import rs.milutinovic.carservice.mechanic.*;
import rs.milutinovic.carservice.servicecatalog.ServiceTypeRepository;
import rs.milutinovic.carservice.vehicle.VehicleRepository;
import rs.milutinovic.carservice.workorder.*;
import rs.milutinovic.carservice.workorder.dto.*;

@Controller @RequiredArgsConstructor @RequestMapping({"/work-orders","/my/work-orders"})
public class WorkOrderPageController {
    private final WorkOrderService orders;
    private final WorkflowService workflow;
    private final WorkflowActors actors;
    private final WorkOrderRepository repository;
    private final VehicleRepository vehicles;
    private final ServiceTypeRepository catalogue;
    private final MechanicRepository mechanics;
    private final MechanicIdentityRepository identities;
    private final UserAccountRepository accounts;
    private String base(Principal p) {return actors.staff(p)?"/work-orders":"/my/work-orders";}
    @GetMapping public String list(Model model,Principal p) {
        model.addAttribute("orders",repository.findAll().stream().filter(o -> actors.visible(o,p)).map(WorkOrderResponse::from).toList());
        model.addAttribute("staff",actors.staff(p));model.addAttribute("admin",actors.admin(p));model.addAttribute("base",base(p));
        model.addAttribute("vehicles",actors.staff(p)?vehicles.findAll():java.util.List.of());
        model.addAttribute("mechanics",actors.admin(p)?mechanics.findAll():java.util.List.of());
        return "workorder/list";
    }
    @GetMapping("/{id}") public String detail(@PathVariable long id,Model m,Principal p) {
        WorkOrder o=orders.getById(id);actors.requireVisible(o,p);
        m.addAttribute("order",WorkOrderResponse.from(o));m.addAttribute("staff",actors.staff(p));m.addAttribute("base",base(p));
        m.addAttribute("catalogue",catalogue.findAll());m.addAttribute("specializations",Specialization.values());
        MechanicIdentity duty=identities.findByEmailIgnoreCase(p.getName()).orElse(null);
        boolean active=duty!=null && duty.getMechanic().isActive();
        m.addAttribute("assigned",active && o.getMechanic()!=null && o.getMechanic().getId().equals(duty.getMechanic().getId()));
        m.addAttribute("inspector",active && duty.isCanInspect());return "workorder/detail";
    }
    @PostMapping("/new") public String create(@RequestParam long vehicleId,@RequestParam(defaultValue="") String notes,Principal p,RedirectAttributes flash) {
        actors.requireStaff(p);
        try {return "redirect:/work-orders/"+orders.create(new CreateWorkOrderRequest(vehicleId,notes)).getId();}
        catch(IllegalArgumentException|rs.milutinovic.carservice.common.exception.InvalidStateException ex) {flash.addFlashAttribute("error",ex.getMessage());return "redirect:/work-orders";}
    }
    @PostMapping("/identity") public String identity(@RequestParam String email,@RequestParam long mechanicId,@RequestParam(defaultValue="false") boolean canInspect,Principal p,RedirectAttributes flash) {
        if(!actors.admin(p)) throw new AccessDeniedException("Admin required");
        UserAccount a=accounts.findByEmailIgnoreCase(email.strip()).filter(UserAccount::isEnabled).orElseThrow(() -> new IllegalArgumentException("Enabled staff account required"));
        if(a.getRole()==Role.CUSTOMER) throw new AccessDeniedException("A customer cannot hold mechanic duty");
        MechanicIdentity i=identities.findByEmailIgnoreCase(a.getEmail()).orElseGet(MechanicIdentity::new);
        i.setEmail(a.getEmail());i.setMechanic(mechanics.findById(mechanicId).orElseThrow());i.setCanInspect(canInspect);identities.save(i);
        flash.addFlashAttribute("success","Mechanic duty saved");return "redirect:/work-orders";
    }
    @PostMapping("/{id}/{action}") public String action(@PathVariable long id,@PathVariable String action,@RequestParam java.util.Map<String,String> q,Principal p,RedirectAttributes flash) {
        try {
            if(!java.util.Set.of("approve","reject").contains(action)) actors.requireStaff(p);
            switch(action) {
                case "item" -> orders.addItem(id,new AddItemRequest(Long.valueOf(q.get("serviceTypeId")),Integer.valueOf(q.get("quantity"))));
                case "quote" -> workflow.quote(id,q.get("diagnosis"),new BigDecimal(q.get("amount")),Specialization.valueOf(q.get("specialization")));
                case "approve","reject" -> workflow.decide(id,actors.owner(p),action.equals("approve"));
                case "assign" -> workflow.autoAssign(id);
                case "start" -> orders.changeStatus(id,WorkOrderStatus.IN_PROGRESS);
                case "clock-in","clock-out" -> workflow.clock(id,actors.mechanic(p,false).getMechanic().getId(),action.equals("clock-in"));
                case "submit-qc" -> {actors.requireAssigned(orders.getById(id),p);orders.changeStatus(id,WorkOrderStatus.QUALITY_CHECK);}
                case "pass","fail" -> workflow.quality(id,actors.mechanic(p,true).getMechanic().getId(),action.equals("pass"),q.get("notes"));
                case "cancel" -> orders.changeStatus(id,WorkOrderStatus.CANCELLED);
                default -> throw new IllegalArgumentException("Unknown action");
            }
            flash.addFlashAttribute("success","Saved: "+action);
        } catch(AccessDeniedException ex) {throw ex;}
        catch(IllegalArgumentException|rs.milutinovic.carservice.common.exception.InvalidStateException ex) {flash.addFlashAttribute("error",ex.getMessage());}
        return "redirect:"+base(p)+"/"+id;
    }
}
