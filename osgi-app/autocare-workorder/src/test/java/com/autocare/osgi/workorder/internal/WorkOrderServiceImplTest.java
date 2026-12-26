package com.autocare.osgi.workorder.internal;

import com.autocare.osgi.customer.internal.*;
import com.autocare.osgi.workorder.api.*;
import com.autocare.osgi.appointment.internal.AppointmentServiceImpl;
import com.autocare.osgi.customer.api.*;
import java.math.BigDecimal;
import java.lang.reflect.Field;
import java.time.LocalDate;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class WorkOrderServiceImplTest {
    CustomerServiceImpl customers; AccountServiceImpl accounts; WorkOrderServiceImpl service;
    final String advisor="advisor@example.com", owner="ahmad@example.com",tech="tech1@example.com",qc="tech2@example.com";
    @BeforeEach void setUp() {
        customers=new CustomerServiceImpl();accounts=new AccountServiceImpl(customers);
        long id=customers.findCustomerByEmail(owner).orElseThrow().id();
        customers.addVehicle(id,"VKA8821","Perodua","Myvi",2022,"MNB12345678901234");
        service=new WorkOrderServiceImpl(customers,accounts);
    }
    long approved() {long id=service.create(advisor,"VKA8821","Oil service").id();service.quote(advisor,id,"Inspect oil",new BigDecimal("150.00"),"GENERAL");service.decide(owner,id,true);return id;}
    long started() {long id=approved();assertEquals(1L,service.autoAssign(advisor,id).mechanicId());service.start(advisor,id);return id;}
    @Test void consentRevisionOwnershipAndAccountRoles() {
        long id=service.create(advisor,"VKA8821","Oil service").id();
        assertThrows(WorkOrderException.class,()->service.autoAssign(advisor,id));
        service.quote(advisor,id,"Inspect oil",new BigDecimal("150"),"GENERAL");
        assertThrows(WorkOrderException.class,()->service.decide(advisor,id,true));
        accounts.register("Other","Owner","other@example.com","0129999999","password123");
        assertThrows(WorkOrderException.class,()->service.decide("other@example.com",id,true));
        service.decide(owner,id,true);service.quote(advisor,id,"Revised",new BigDecimal("140"),"GENERAL");
        assertNull(service.get(owner,id).approved());
    }
    @Test void completeWorkflowRejectsClockGuardsAndRequiresIndependentInspection() {
        long id=started();service.clock(tech,id,true);
        assertThrows(WorkOrderException.class,()->service.clock(tech,id,true));
        assertThrows(WorkOrderException.class,()->service.submit(tech,id));
        service.clock(tech,id,false);service.submit(tech,id);
        assertThrows(WorkOrderException.class,()->service.inspect(tech,id,true,"Self check"));
        assertEquals("IN_PROGRESS",service.inspect(qc,id,false,"Clean and rework").status());
        service.submit(tech,id);assertEquals("COMPLETED",service.inspect(qc,id,true,"Passed road test").status());
        assertThrows(WorkOrderException.class,()->service.cancel(advisor,id));
    }
    @Test void allocationTracksWorkloadAndDisabledAccounts() {
        long first=approved();assertEquals(1L,service.autoAssign(advisor,first).mechanicId());
        long second=approved();assertEquals(2L,service.autoAssign(advisor,second).mechanicId());
        accounts.setEnabled(qc,false,"admin@example.com");
        long third=approved();assertEquals(1L,service.autoAssign(advisor,third).mechanicId());
        assertThrows(WorkOrderException.class,()->service.clock(qc,first,true));
    }
    @Test void moduleOneLookupTracksOpenOrdersAndServiceHistory() throws Exception {
        Field lookup=CustomerServiceImpl.class.getDeclaredField("workOrders");lookup.setAccessible(true);lookup.set(customers,service);
        long id=service.create(advisor,"VKA8821","Oil service").id();
        assertTrue(service.hasOpenWorkOrder("vka8821"));assertEquals("WO-"+id,customers.serviceHistory("VKA8821").orElseThrow().get(0).workOrderNumber());
        service.cancel(advisor,id);assertFalse(service.hasOpenWorkOrder("VKA8821"));
    }
    @Test void appointmentCallbackCreatesRealOrderAndUnavailableServiceDoesNotConvert() throws Exception {
        var appointments=new AppointmentServiceImpl();set(appointments,"customers",customers);
        var bay=appointments.addBay("Bay","General");
        var a=appointments.bookAppointment("VKA8821","Oil service",bay.id(),"Hafiz Rahman",LocalDate.now().plusDays(4),"09:00","");
        assertThrows(com.autocare.osgi.appointment.api.AppointmentException.class,()->appointments.convertToWorkOrder(a.id()));
        var bridge=new AppointmentWorkOrderBridge();set(bridge,"orders",service);set(appointments,"workOrders",bridge);
        long id=appointments.convertToWorkOrder(a.id()).workOrderId();
        assertEquals("RECEIVED",service.get(owner,id).status());assertEquals("Oil service",service.get(owner,id).service());
    }
    @Test void commandSessionPersistsAndFailedLoginClearsIt() throws Exception {
        var commands=new WorkOrderCommands();set(commands,"accounts",accounts);set(commands,"orders",service);
        commands.login(advisor,"advisor123");commands.create("VKA8821","Oil service");assertEquals(1,service.list(advisor).size());
        assertThrows(WorkOrderException.class,()->commands.login(advisor,"wrong"));
        commands.create("VKA8821","No session");assertEquals(1,service.list(advisor).size());
    }
    static void set(Object target,String name,Object value) throws Exception {Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);f.set(target,value);}
}
