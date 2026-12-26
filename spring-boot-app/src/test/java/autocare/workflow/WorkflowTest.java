package autocare.workflow;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class WorkflowTest {
    private Workflow quoted() {var w=new Workflow();w.quote("Replace worn brake pads",new BigDecimal("250.00"),"GENERAL");return w;}
    private Workflow working() {var w=quoted();w.decide(1,1,true);w.assign(2);w.start();return w;}
    @Test void ownerAndApprovalRequired() {var w=quoted();assertThrows(IllegalStateException.class,()->w.decide(2,1,true));w.assign(2);assertThrows(IllegalStateException.class,w::start);}
    @Test void rejectsUntilRevisionAndClearsConsent() {var w=quoted();w.decide(1,1,false);assertThrows(IllegalStateException.class,()->w.decide(1,1,true));assertThrows(IllegalStateException.class,w::start);w.quote("Revised",new BigDecimal("200"),"GENERAL");assertNull(w.getApproved());w.decide(1,1,true);}
    @Test void selectsActiveSpecialistWithLeastOpenJobsAndStableTie() {var w=quoted();w.decide(1,1,true);assertEquals(3,w.autoAssign(List.of(new Workflow.Candidate(1,"ELECTRICAL",true,0),new Workflow.Candidate(2,"GENERAL",false,0),new Workflow.Candidate(4,"GENERAL",true,1),new Workflow.Candidate(3,"GENERAL",true,1),new Workflow.Candidate(5,"GENERAL",true,2))));}
    @Test void noMatchingMechanicDoesNotAssign() {var w=quoted();w.decide(1,1,true);assertThrows(IllegalStateException.class,()->w.autoAssign(List.of()));assertNull(w.getMechanicId());}
    @Test void clocksEnforceOwnershipOrderingAndDuplicateProtection() {var w=working();var t=Instant.parse("2026-12-14T08:00:00Z");assertThrows(IllegalStateException.class,()->w.clockIn(3,t));w.clockIn(2,t);assertThrows(IllegalStateException.class,()->w.clockIn(2,t));assertThrows(IllegalStateException.class,()->w.clockOut(2,t.minusSeconds(1)));assertThrows(IllegalStateException.class,()->w.submitQuality(1));w.clockOut(2,t.plusSeconds(120));assertEquals(120,w.getElapsedSeconds());assertThrows(IllegalStateException.class,()->w.clockOut(2,t));}
    @Test void qualityRequiresTimeServicesAndIndependentActiveInspector() {var w=working();assertThrows(IllegalStateException.class,()->w.submitQuality(1));var t=Instant.now();w.clockIn(2,t);w.clockOut(2,t.plusSeconds(10));assertThrows(IllegalStateException.class,()->w.submitQuality(0));w.submitQuality(1);assertThrows(IllegalStateException.class,()->w.inspect(2,true,true,"self"));assertThrows(IllegalStateException.class,()->w.inspect(3,false,true,"inactive"));w.inspect(3,true,false,"Leak found");assertEquals("IN_PROGRESS",w.getStage());w.submitQuality(1);w.inspect(3,true,true,"Leak repaired and road tested");assertEquals("COMPLETED",w.getStage());assertThrows(IllegalStateException.class,w::cancel);}
    @Test void priceValidationAndFreeze() {var w=new Workflow();assertThrows(IllegalStateException.class,()->w.quote("bad",new BigDecimal("0"),"GENERAL"));assertThrows(IllegalStateException.class,()->w.quote("bad",new BigDecimal("1.001"),"GENERAL"));assertThrows(IllegalStateException.class,()->w.quote("bad",BigDecimal.ONE,"UNKNOWN"));var running=working();assertThrows(IllegalStateException.class,()->running.quote("changed",BigDecimal.ONE,"GENERAL"));}
    @Test void cancellationRequiresClockOut() {var w=working();w.clockIn(2,Instant.now());assertThrows(IllegalStateException.class,w::cancel);w.clockOut(2,Instant.now());w.cancel();assertEquals("CANCELLED",w.getStage());}
}
