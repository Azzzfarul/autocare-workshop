package com.autocare.osgi.workorder.internal;

import autocare.workflow.Workflow;
import com.autocare.osgi.customer.api.*;
import com.autocare.osgi.workorder.api.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.function.Consumer;
import org.osgi.service.component.annotations.*;

/** DS service; state belongs to this bundle and resets when its component is recreated. */
@Component(service={WorkOrderService.class,WorkOrderLookup.class},immediate=true)
public class WorkOrderServiceImpl implements WorkOrderService,WorkOrderLookup {
    private final CustomerService customers;
    private final AccountService accounts;
    private final Map<Long,Job> jobs=new LinkedHashMap<>();
    private long nextId=1001;
    private record Duty(long id,String email,String specialization,boolean inspector) {}
    private final List<Duty> duties=List.of(new Duty(1,"tech1@example.com","GENERAL",false),new Duty(2,"tech2@example.com","GENERAL",true));
    private record Job(long id,String plate,String service,Instant created,Workflow workflow) {}
    @Activate public WorkOrderServiceImpl(@Reference CustomerService customers,@Reference AccountService accounts) {
        this.customers=customers;this.accounts=accounts;
        for(Duty d:duties) if(accounts.findAccount(d.email()).isEmpty()) accounts.createStaff(d.email(),"mechanic123",Role.SERVICE_ADVISOR);
    }
    private Account account(String email) {
        return accounts.findAccount(email).filter(Account::enabled).orElseThrow(() -> new WorkOrderException("Enabled Module 1 login required"));
    }
    private void staff(String email) {if(!account(email).role().isStaff()) throw new WorkOrderException("Staff account required");}
    private Duty duty(String email,boolean inspection) {
        staff(email);return duties.stream().filter(d -> d.email().equalsIgnoreCase(email) && (!inspection || d.inspector()))
            .findFirst().orElseThrow(() -> new WorkOrderException("Mechanic duty/inspection permission required"));
    }
    private boolean active(Duty d) {return accounts.findAccount(d.email()).filter(Account::enabled).filter(a -> a.role().isStaff()).isPresent();}
    private Job job(long id) {Job j=jobs.get(id);if(j==null) throw new WorkOrderException("No work order #"+id);return j;}
    private boolean visible(String email,Job j) {Account a=account(email);return a.role().isStaff() || Objects.equals(a.customerId(),customers.getVehicle(j.plate()).ownerId());}
    private WorkOrderView view(Job j) {Workflow w=j.workflow();return new WorkOrderView(j.id(),j.plate(),j.service(),w.getStage(),w.getDiagnosis(),w.getQuotation(),w.getApproved(),w.getMechanicId(),w.getElapsedSeconds(),w.getQualityNotes(),w.getEvents().stream().map(e -> e.action()+": "+e.detail()).toList());}
    private WorkOrderView change(long id,Consumer<Workflow> action) {
        Job j=job(id);try {action.accept(j.workflow());return view(j);}catch(IllegalStateException|IllegalArgumentException ex){throw new WorkOrderException(ex.getMessage());}
    }
    @Override public synchronized List<WorkOrderView> list(String email) {account(email);return jobs.values().stream().filter(j -> visible(email,j)).map(this::view).toList();}
    @Override public synchronized WorkOrderView get(String email,long id) {Job j=job(id);if(!visible(email,j)) throw new WorkOrderException("Not your work order");return view(j);}
    @Override public synchronized WorkOrderView create(String email,String plate,String service) {staff(email);return view(job(createFromAppointment(plate,service,"")));}
    @Override public synchronized long createFromAppointment(String plate,String service,String notes) {
        String normal=customers.getVehicle(plate).plate();
        if(service==null || service.isBlank() || service.length()>200) throw new WorkOrderException("Service description required (max 200)");
        long id=nextId++;jobs.put(id,new Job(id,normal,service.trim(),Instant.now(),new Workflow()));return id;
    }
    @Override public synchronized WorkOrderView quote(String email,long id,String diagnosis,BigDecimal amount,String specialization) {staff(email);return change(id,w -> w.quote(diagnosis,amount,specialization));}
    @Override public synchronized WorkOrderView decide(String email,long id,boolean accepted) {
        Account a=account(email);if(a.role()!=Role.CUSTOMER || a.customerId()==null) throw new WorkOrderException("Customer login required");
        return change(id,w -> w.decide(a.customerId(),customers.getVehicle(job(id).plate()).ownerId(),accepted));
    }
    @Override public synchronized WorkOrderView autoAssign(String email,long id) {
        staff(email);return change(id,w -> w.autoAssign(duties.stream().map(d -> new Workflow.Candidate(d.id(),d.specialization(),active(d),jobs.values().stream()
            .filter(j -> j.id()!=id && Objects.equals(j.workflow().getMechanicId(),d.id()) && !Set.of("COMPLETED","CANCELLED").contains(j.workflow().getStage())).count())).toList()));
    }
    @Override public synchronized WorkOrderView start(String email,long id) {staff(email);return change(id,Workflow::start);}
    @Override public synchronized WorkOrderView clock(String email,long id,boolean in) {Duty d=duty(email,false);return change(id,w -> {if(in)w.clockIn(d.id(),Instant.now());else w.clockOut(d.id(),Instant.now());});}
    @Override public synchronized WorkOrderView submit(String email,long id) {
        Duty d=duty(email,false);if(!Objects.equals(job(id).workflow().getMechanicId(),d.id())) throw new WorkOrderException("Assigned mechanic required");
        return change(id,w -> w.submitQuality(1));
    }
    @Override public synchronized WorkOrderView inspect(String email,long id,boolean passed,String notes) {Duty d=duty(email,true);return change(id,w -> w.inspect(d.id(),active(d),passed,notes));}
    @Override public synchronized WorkOrderView cancel(String email,long id) {staff(email);return change(id,Workflow::cancel);}
    @Override public synchronized boolean hasOpenWorkOrder(String plate) {return jobs.values().stream().anyMatch(j -> j.plate().equalsIgnoreCase(plate) && !Set.of("COMPLETED","CANCELLED").contains(j.workflow().getStage()));}
    @Override public synchronized List<ServiceRecord> serviceHistory(String plate) {return jobs.values().stream().filter(j -> j.plate().equalsIgnoreCase(plate)).sorted(Comparator.comparing(Job::created).reversed())
        .map(j -> new ServiceRecord("WO-"+j.id(),j.created().atZone(ZoneOffset.UTC).toLocalDate(),j.service(),j.workflow().getStage())).toList();}
}
