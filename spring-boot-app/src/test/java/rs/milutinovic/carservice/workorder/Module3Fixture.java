package rs.milutinovic.carservice.workorder;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.*;
import org.springframework.transaction.annotation.Transactional;
import rs.milutinovic.carservice.account.*;
import rs.milutinovic.carservice.customer.*;
import rs.milutinovic.carservice.vehicle.*;
import rs.milutinovic.carservice.mechanic.*;
import rs.milutinovic.carservice.servicecatalog.*;
import java.math.BigDecimal;
import java.util.UUID;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
abstract class Module3Fixture {
 @Autowired MockMvc mvc;
 @Autowired CustomerRepository customers; @Autowired VehicleRepository vehicles;
 @Autowired MechanicRepository mechanics; @Autowired ServiceTypeRepository services; @Autowired WorkOrderRepository orders;
 @Autowired UserAccountRepository accounts; @Autowired MechanicIdentityRepository identities;
 @Autowired WorkflowService workflow;
 long id,owner,mechanic,inspector,service;String ownerEmail,techEmail,inspectorEmail;
 @BeforeEach void data() {
  mechanics.findAll().forEach(m -> m.setActive(false));
  String tag=UUID.randomUUID().toString();ownerEmail=tag+"@example.test";techEmail="tech-"+ownerEmail;inspectorEmail="qc-"+ownerEmail;
  var c=customers.save(Customer.builder().firstName("Aina").lastName("Module3").email(ownerEmail).phone("0123456789").build());owner=c.getId();
  var v=vehicles.save(Vehicle.builder().customer(c).make("Perodua").model("Myvi").year(2022).vin(tag.substring(0,17)).licensePlate(tag.substring(0,10)).build());
  var m=mechanics.save(Mechanic.builder().firstName("Tech").lastName("Module3").specialization(Specialization.DIAGNOSTICS).active(true).build());mechanic=m.getId();
  var q=mechanics.save(Mechanic.builder().firstName("Inspector").lastName("Module3").specialization(Specialization.GENERAL).active(true).build());inspector=q.getId();
  accounts.save(UserAccount.builder().email(ownerEmail).passwordHash("unused-in-mockmvc").role(Role.CUSTOMER).customer(c).build());
  for(String email:java.util.List.of(techEmail,inspectorEmail)) accounts.save(UserAccount.builder().email(email).passwordHash("unused-in-mockmvc").role(Role.SERVICE_ADVISOR).build());
  duty(techEmail,m,true);duty(inspectorEmail,q,true);
  service=services.save(ServiceType.builder().code(tag.substring(0,20)).name("Inspection").basePrice(new BigDecimal("90")).estimatedMinutes(30).build()).getId();
  id=orders.save(WorkOrder.builder().vehicle(v).notes("Check warning light").build()).getId();
 }
 void duty(String email,Mechanic m,boolean inspect) {var i=new MechanicIdentity();i.setEmail(email);i.setMechanic(m);i.setCanInspect(inspect);identities.save(i);}
 ResultActions postAs(String action,String body,String email,String role) throws Exception {
  return mvc.perform(post("/api/work-orders/"+id+"/"+action).with(csrf()).with(user(email).roles(role)).contentType(MediaType.APPLICATION_JSON).content(body));
 }
 ResultActions staff(String action,String body) throws Exception {return postAs(action,body,"advisor@example.com","SERVICE_ADVISOR");}
 void quote() throws Exception {
  if(orders.findById(id).orElseThrow().getStatus()==WorkOrderStatus.RECEIVED)
   staff("items","{\"serviceTypeId\":"+service+",\"quantity\":1}").andExpect(status().isOk());
  staff("quotation","{\"diagnosis\":\"Diagnostic check\",\"amount\":90,\"specialization\":\"DIAGNOSTICS\"}").andExpect(status().isOk());
 }
 void approve() throws Exception {postAs("approval","{\"customerId\":"+owner+",\"accepted\":true}",ownerEmail,"CUSTOMER").andExpect(status().isOk());}
 void start() throws Exception {quote();approve();staff("auto-assign","{}").andExpect(status().isOk()).andExpect(jsonPath("$.mechanicId").value(mechanic));staff("status","{\"status\":\"IN_PROGRESS\"}").andExpect(status().isOk());}
 void recordTime() throws Exception {postAs("clock-in","{\"mechanicId\":"+mechanic+"}",techEmail,"SERVICE_ADVISOR").andExpect(status().isOk());postAs("clock-out","{\"mechanicId\":"+mechanic+"}",techEmail,"SERVICE_ADVISOR").andExpect(status().isOk());}
 void submit() throws Exception {postAs("submit-quality","{}",techEmail,"SERVICE_ADVISOR").andExpect(status().isOk());}
 void inspect(boolean pass) throws Exception {postAs("quality-check","{\"inspectorId\":"+inspector+",\"passed\":"+pass+",\"notes\":\"Road test\"}",inspectorEmail,"SERVICE_ADVISOR").andExpect(status().isOk());}
}
