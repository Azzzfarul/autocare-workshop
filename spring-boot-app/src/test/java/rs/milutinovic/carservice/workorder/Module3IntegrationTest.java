package rs.milutinovic.carservice.workorder;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class Module3IntegrationTest extends Module3Fixture {
 @Test void quotationOwnershipRevisionAndRoleGuards() throws Exception {
  quote();staff("auto-assign","{}").andExpect(status().isUnprocessableEntity());
  postAs("approval","{\"customerId\":999,\"accepted\":true}",ownerEmail,"CUSTOMER").andExpect(status().isForbidden());
  postAs("approval","{\"customerId\":"+owner+",\"accepted\":true}","ahmad@example.com","CUSTOMER").andExpect(status().isForbidden());
  approve();quote();
  mvc.perform(get("/api/work-orders/"+id).with(user(ownerEmail).roles("CUSTOMER"))).andExpect(jsonPath("$.workflow.approved").isEmpty());
  postAs("auto-assign","{}",ownerEmail,"CUSTOMER").andExpect(status().isForbidden());
 }
 @Test void timeRecordingIndependentInspectionAndRework() throws Exception {
  start();staff("status","{\"status\":\"COMPLETED\"}").andExpect(status().isUnprocessableEntity());
  postAs("clock-in","{\"mechanicId\":"+mechanic+"}",techEmail,"SERVICE_ADVISOR").andExpect(status().isOk());
  postAs("clock-in","{\"mechanicId\":"+mechanic+"}",techEmail,"SERVICE_ADVISOR").andExpect(status().isUnprocessableEntity());
  postAs("submit-quality","{}",techEmail,"SERVICE_ADVISOR").andExpect(status().isUnprocessableEntity());
  postAs("clock-out","{\"mechanicId\":"+mechanic+"}",techEmail,"SERVICE_ADVISOR").andExpect(status().isOk());submit();
  postAs("quality-check","{\"inspectorId\":"+mechanic+",\"passed\":true,\"notes\":\"Self check\"}",techEmail,"SERVICE_ADVISOR").andExpect(status().isUnprocessableEntity());
  inspect(false);submit();inspect(true);
  mvc.perform(get("/api/work-orders/"+id).with(user(ownerEmail).roles("CUSTOMER"))).andExpect(jsonPath("$.status").value("COMPLETED")).andExpect(jsonPath("$.completedAt").isNotEmpty()).andExpect(jsonPath("$.workflow.sessions.length()").value(1));
  staff("status","{\"status\":\"CANCELLED\"}").andExpect(status().isUnprocessableEntity());
 }
 @Test void sharedPagesRenderAndCustomerIsolationHolds() throws Exception {
  quote();
  mvc.perform(get("/work-orders").with(user("advisor@example.com").roles("SERVICE_ADVISOR"))).andExpect(status().isOk()).andExpect(view().name("workorder/list"));
  mvc.perform(get("/work-orders/"+id).with(user("advisor@example.com").roles("SERVICE_ADVISOR"))).andExpect(status().isOk()).andExpect(view().name("workorder/detail"));
  mvc.perform(get("/my/work-orders/"+id).with(user(ownerEmail).roles("CUSTOMER"))).andExpect(status().isOk());
  mvc.perform(get("/my/work-orders/"+id).with(user("ahmad@example.com").roles("CUSTOMER"))).andExpect(status().isForbidden());
  mvc.perform(get("/api/work-orders/"+id).with(user("ahmad@example.com").roles("CUSTOMER"))).andExpect(status().isForbidden());
 }
 @Test void accountDutyPreventsMechanicIdSpoofing() throws Exception {
  start();postAs("clock-in","{\"mechanicId\":"+mechanic+"}",inspectorEmail,"SERVICE_ADVISOR").andExpect(status().isForbidden());
  postAs("clock-in","{\"mechanicId\":"+mechanic+"}","advisor@example.com","SERVICE_ADVISOR").andExpect(status().isForbidden());
 }
 @Test void apiRequiresAuthenticationAndCsrf() throws Exception {
  mvc.perform(get("/api/work-orders/"+id)).andExpect(status().isUnauthorized());
  mvc.perform(post("/api/work-orders/"+id+"/quotation").with(user("advisor@example.com").roles("SERVICE_ADVISOR")).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
 }
}
