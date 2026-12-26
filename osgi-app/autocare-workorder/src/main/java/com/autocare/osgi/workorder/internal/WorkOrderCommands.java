package com.autocare.osgi.workorder.internal;

import com.autocare.osgi.customer.api.*;
import com.autocare.osgi.workorder.api.*;
import java.math.BigDecimal;
import org.osgi.service.component.annotations.*;

@Component(service=WorkOrderCommands.class,immediate=true,property={
 "osgi.command.scope=workorder","osgi.command.function=login","osgi.command.function=logout",
 "osgi.command.function=list","osgi.command.function=show","osgi.command.function=create",
 "osgi.command.function=quote","osgi.command.function=approve","osgi.command.function=reject",
 "osgi.command.function=assign","osgi.command.function=start","osgi.command.function=clockin",
 "osgi.command.function=clockout","osgi.command.function=submit","osgi.command.function=pass",
 "osgi.command.function=fail","osgi.command.function=cancel"})
public class WorkOrderCommands {
    @Reference private AccountService accounts;
    @Reference private WorkOrderService orders;
    private String email;
    public void login(String email,String password) {
        this.email=null;Account a=accounts.login(email,password).orElseThrow(() -> new WorkOrderException("Invalid login"));
        this.email=a.email();System.out.println("Work order session: "+this.email);
    }
    public void logout() {email=null;System.out.println("Work order session ended");}
    private String user() {if(email==null) throw new WorkOrderException("Use workorder:login first");return email;}
    private void run(Runnable r) {try{r.run();}catch(WorkOrderException|IllegalArgumentException ex){System.out.println("Refused: "+ex.getMessage());}}
    private void show(WorkOrderView o) {System.out.printf("WO #%d | %s | %s | approval=%s | mechanic=%s | time=%ds | %s%n",o.id(),o.plate(),o.status(),o.approved(),o.mechanicId(),o.elapsedSeconds(),o.qualityNotes());}
    public void list() {run(() -> orders.list(user()).forEach(this::show));}
    public void show(long id) {run(() -> show(orders.get(user(),id)));}
    public void create(String plate,String service) {run(() -> show(orders.create(user(),plate,service)));}
    public void quote(long id,String diagnosis,String amount,String specialization) {run(() -> show(orders.quote(user(),id,diagnosis,new BigDecimal(amount),specialization)));}
    public void approve(long id) {run(() -> show(orders.decide(user(),id,true)));}
    public void reject(long id) {run(() -> show(orders.decide(user(),id,false)));}
    public void assign(long id) {run(() -> show(orders.autoAssign(user(),id)));}
    public void start(long id) {run(() -> show(orders.start(user(),id)));}
    public void clockin(long id) {run(() -> show(orders.clock(user(),id,true)));}
    public void clockout(long id) {run(() -> show(orders.clock(user(),id,false)));}
    public void submit(long id) {run(() -> show(orders.submit(user(),id)));}
    public void pass(long id,String notes) {run(() -> show(orders.inspect(user(),id,true,notes)));}
    public void fail(long id,String notes) {run(() -> show(orders.inspect(user(),id,false,notes)));}
    public void cancel(long id) {run(() -> show(orders.cancel(user(),id)));}
}
