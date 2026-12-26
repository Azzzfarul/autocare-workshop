package com.autocare.osgi.workorder.internal;
import com.autocare.osgi.appointment.api.WorkOrderCreation;
import com.autocare.osgi.workorder.api.WorkOrderService;
import org.osgi.service.component.annotations.*;
/** Module 2 owns the required contract; Module 3 supplies the real work-order ID. */
@Component(service=WorkOrderCreation.class)
public class AppointmentWorkOrderBridge implements WorkOrderCreation {
    @Reference private WorkOrderService orders;
    public long create(String plate,String service,String notes) {return orders.createFromAppointment(plate,service,notes);}
}
