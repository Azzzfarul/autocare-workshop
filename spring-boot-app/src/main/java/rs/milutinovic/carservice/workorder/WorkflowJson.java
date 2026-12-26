package rs.milutinovic.carservice.workorder;
import autocare.workflow.Workflow;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.annotation.*;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
final class WorkflowJson {
    private static final ObjectMapper MAPPER = new ObjectMapper().registerModule(new JavaTimeModule())
        .setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.NONE)
        .setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
    static Workflow read(String json) {
        try { return json == null ? new Workflow() : MAPPER.readValue(json, Workflow.class); }
        catch (Exception ex) { throw new IllegalStateException("Cannot read workflow state", ex); }
    }
    static String write(Workflow workflow) {
        try { return MAPPER.writeValueAsString(workflow); }
        catch (Exception ex) { throw new IllegalStateException("Cannot persist workflow state", ex); }
    }
}
