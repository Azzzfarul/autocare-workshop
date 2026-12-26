package autocare.workflow;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

/** Framework-independent aggregate. Both Spring and Felix execute these rules. */
public final class Workflow implements Serializable {
    public record Candidate(long id, String specialization, boolean active, long workload) {}
    public record Session(long mechanicId, Instant start, Instant end) implements Serializable {}
    public record Event(Instant at, String action, String detail) implements Serializable {}
    private String stage = "RECEIVED";
    private String diagnosis;
    private BigDecimal quotation;
    private String specialization;
    private Boolean approved;
    private Long customerId;
    private Long mechanicId;
    private Long inspectorId;
    private String qualityNotes;
    private List<Session> sessions = new ArrayList<>();
    private List<Event> events = new ArrayList<>();

    public Workflow() {}
    /** Preserve pre-extension rows without fabricating consent or time records. */
    public static Workflow legacy(String stage, Long mechanicId) {
        Workflow w = new Workflow(); w.stage = stage; w.mechanicId = mechanicId;
        w.event("LEGACY_IMPORTED", "No historical approval or time records inferred"); return w;
    }
    public String getStage() { return stage; }
    public String getDiagnosis() { return diagnosis; }
    public BigDecimal getQuotation() { return quotation; }
    public String getSpecialization() { return specialization; }
    public Boolean getApproved() { return approved; }
    public Long getCustomerId() { return customerId; }
    public Long getMechanicId() { return mechanicId; }
    public Long getInspectorId() { return inspectorId; }
    public String getQualityNotes() { return qualityNotes; }
    public List<Session> getSessions() { return List.copyOf(sessions); }
    public List<Event> getEvents() { return List.copyOf(events); }
    public boolean isClockRunning() { return sessions.stream().anyMatch(s -> s.end() == null); }
    public long getElapsedSeconds() { return elapsedSeconds(Instant.now()); }
    public long elapsedSeconds(Instant now) {
        return sessions.stream().mapToLong(s -> Duration.between(s.start(), s.end() == null ? now : s.end()).getSeconds()).sum();
    }
    private void require(boolean ok, String message) { if (!ok) throw new IllegalStateException(message); }
    private void event(String action, String detail) { events.add(new Event(Instant.now(), action, detail)); }
    private void stage(String expected) { require(expected.equals(stage), "Action requires " + expected + "; current status is " + stage); }
    private void text(String value, int max, String label) { require(value != null && !value.isBlank() && value.length() <= max, label + " is required (max " + max + " characters)"); }
    public void quote(String diagnosis, BigDecimal amount, String specialization) {
        require(stage.equals("RECEIVED") || stage.equals("AWAITING_APPROVAL"), "Quotation is frozen after work starts");
        text(diagnosis, 2000, "Diagnosis");
        require(amount != null && amount.signum() > 0 && amount.scale() <= 2 && amount.compareTo(new BigDecimal("99999999.99")) <= 0, "Quotation must be a positive amount with at most two decimals");
        require(Set.of("GENERAL", "ELECTRICAL", "BODYWORK", "DIAGNOSTICS").contains(specialization == null ? "" : specialization), "Select a valid specialization");
        if (this.specialization != null && !this.specialization.equals(specialization)) mechanicId = null;
        this.diagnosis = diagnosis.trim(); quotation = amount; this.specialization = specialization;
        approved = null; customerId = null; stage = "AWAITING_APPROVAL";
        event("QUOTATION_SUBMITTED", amount.toPlainString());
    }
    public void decide(long actorCustomerId, long ownerCustomerId, boolean accept) {
        stage("AWAITING_APPROVAL");
        require(actorCustomerId == ownerCustomerId, "Only the vehicle owner may decide this quotation");
        require(approved == null, "Quotation has already been decided; submit a revision first");
        approved = accept; customerId = actorCustomerId;
        event(accept ? "QUOTATION_APPROVED" : "QUOTATION_REJECTED", Long.toString(actorCustomerId));
    }
    public long autoAssign(List<Candidate> candidates) {
        require(stage.equals("AWAITING_APPROVAL") && Boolean.TRUE.equals(approved), "Approve the quotation before assigning a mechanic");
        Candidate selected = candidates.stream().filter(c -> c.active() && c.specialization().equals(specialization))
            .min(Comparator.comparingLong(Candidate::workload).thenComparingLong(Candidate::id))
            .orElseThrow(() -> new IllegalStateException("No active mechanic matches " + specialization));
        assign(selected.id()); return selected.id();
    }
    public void assign(long id) {
        require(stage.equals("RECEIVED") || stage.equals("AWAITING_APPROVAL"), "Cannot reassign after work starts");
        require(id > 0, "Invalid mechanic"); mechanicId = id; event("MECHANIC_ASSIGNED", Long.toString(id));
    }
    public void start() {
        stage("AWAITING_APPROVAL"); require(Boolean.TRUE.equals(approved), "Customer approval is required");
        require(mechanicId != null, "A mechanic must be assigned"); stage = "IN_PROGRESS"; event("WORK_STARTED", "");
    }
    public void clockIn(long actor, Instant now) {
        stage("IN_PROGRESS"); require(Objects.equals(mechanicId, actor), "Only the assigned mechanic may clock in");
        require(!isClockRunning(), "Clock is already running");
        if (!sessions.isEmpty()) require(!now.isBefore(sessions.get(sessions.size()-1).end()), "Clock cannot move backwards");
        sessions.add(new Session(actor, now, null)); event("CLOCK_IN", Long.toString(actor));
    }
    public void clockOut(long actor, Instant now) {
        stage("IN_PROGRESS"); require(Objects.equals(mechanicId, actor), "Only the assigned mechanic may clock out");
        require(isClockRunning(), "No active clock");
        Session s = sessions.get(sessions.size()-1); require(!now.isBefore(s.start()), "Clock cannot move backwards");
        sessions.set(sessions.size()-1, new Session(actor, s.start(), now)); event("CLOCK_OUT", Long.toString(actor));
    }
    public void submitQuality(int itemCount) {
        stage("IN_PROGRESS"); require(itemCount > 0, "At least one service item is required");
        require(!isClockRunning(), "Clock out before quality check"); require(!sessions.isEmpty(), "Record job time before quality check");
        stage = "QUALITY_CHECK"; inspectorId = null; qualityNotes = null; event("QUALITY_REQUESTED", "");
    }
    public void inspect(long inspector, boolean active, boolean passed, String notes) {
        stage("QUALITY_CHECK"); require(active, "Inspector must be active");
        require(!Objects.equals(mechanicId, inspector), "A different mechanic must perform quality check");
        text(notes, 1000, "Quality notes"); inspectorId = inspector; qualityNotes = notes.trim();
        stage = passed ? "COMPLETED" : "IN_PROGRESS"; event(passed ? "QUALITY_PASSED" : "QUALITY_FAILED", notes.trim());
    }
    public void cancel() {
        require(!Set.of("COMPLETED", "CANCELLED").contains(stage), "Terminal work order cannot be cancelled");
        require(!isClockRunning(), "Clock out before cancelling"); stage = "CANCELLED"; event("CANCELLED", "");
    }
}
