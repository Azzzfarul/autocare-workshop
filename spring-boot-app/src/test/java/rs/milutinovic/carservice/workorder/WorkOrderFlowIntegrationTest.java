package rs.milutinovic.carservice.workorder;
import org.junit.jupiter.api.Test;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Regression: the expanded workflow still feeds the team's unchanged billing endpoints. */
class WorkOrderFlowIntegrationTest extends Module3Fixture {
 @Test void fullLifecycle_receivedToInvoicePaid() throws Exception {
  start();recordTime();submit();inspect(true);
  String location=mvc.perform(post("/api/work-orders/"+id+"/invoice").with(csrf()).with(user("advisor@example.com").roles("SERVICE_ADVISOR")))
    .andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
  long invoice=Long.parseLong(location.substring(location.lastIndexOf('/')+1));
  mvc.perform(post("/api/invoices/"+invoice+"/pay")).andExpect(status().isOk()).andExpect(jsonPath("$.paid").value(true));
 }
}
