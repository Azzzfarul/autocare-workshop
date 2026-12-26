package com.autocare.osgi.workorder.api;
import java.math.BigDecimal;
import java.util.List;
/** Email is the verified Module 1 command-session identity; commands never accept an actor ID. */
public interface WorkOrderService {
    List<WorkOrderView> list(String email);
    WorkOrderView get(String email,long id);
    WorkOrderView create(String email,String plate,String service);
    long createFromAppointment(String plate,String service,String notes);
    WorkOrderView quote(String email,long id,String diagnosis,BigDecimal amount,String specialization);
    WorkOrderView decide(String email,long id,boolean accepted);
    WorkOrderView autoAssign(String email,long id);
    WorkOrderView start(String email,long id);
    WorkOrderView clock(String email,long id,boolean in);
    WorkOrderView submit(String email,long id);
    WorkOrderView inspect(String email,long id,boolean passed,String notes);
    WorkOrderView cancel(String email,long id);
}
