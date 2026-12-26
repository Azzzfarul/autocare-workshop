package rs.milutinovic.carservice.workorder;

import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.account.*;

@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class WorkflowActors {
    private final UserAccountRepository accounts;
    private final MechanicIdentityRepository identities;
    public boolean staff(Principal p) {
        return p instanceof Authentication a && a.isAuthenticated() && a.getAuthorities().stream()
            .anyMatch(x -> x.getAuthority().equals("ROLE_ADMIN") || x.getAuthority().equals("ROLE_SERVICE_ADVISOR"));
    }
    public boolean admin(Principal p) {
        return p instanceof Authentication a && a.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_ADMIN"));
    }
    public void requireStaff(Principal p) { if(!staff(p)) throw denied("Staff account required"); }
    public long owner(Principal p) {
        UserAccount a=account(p);
        if(a.getRole()!=Role.CUSTOMER || a.getCustomer()==null) throw denied("Customer account required");
        return a.getCustomer().getId();
    }
    public MechanicIdentity mechanic(Principal p, boolean inspection) {
        requireStaff(p); account(p);
        MechanicIdentity i=identities.findByEmailIgnoreCase(p.getName()).orElseThrow(() -> denied("No mechanic duty assigned to this staff account"));
        if(!i.getMechanic().isActive() || (inspection && !i.isCanInspect())) throw denied("Active mechanic with the required duty permission needed");
        return i;
    }
    public boolean visible(WorkOrder order, Principal p) {
        return staff(p) || owner(p)==order.getVehicle().getCustomer().getId();
    }
    public void requireVisible(WorkOrder order, Principal p) { if(!visible(order,p)) throw denied("Not your work order"); }
    public void requireAssigned(WorkOrder order, Principal p) {
        long id=mechanic(p,false).getMechanic().getId();
        if(order.getMechanic()==null || order.getMechanic().getId()!=id) throw denied("Assigned mechanic required");
    }
    private UserAccount account(Principal p) {
        if(p==null) throw denied("Login required");
        return accounts.findByEmailIgnoreCase(p.getName()).filter(UserAccount::isEnabled).orElseThrow(() -> denied("Enabled Module 1 account required"));
    }
    private static AccessDeniedException denied(String message) { return new AccessDeniedException(message); }
}
