package rs.milutinovic.carservice.workorder;
import java.util.Set;
public enum WorkOrderStatus {
    RECEIVED, AWAITING_APPROVAL, IN_PROGRESS, QUALITY_CHECK, COMPLETED, CANCELLED;
    public boolean canTransitionTo(WorkOrderStatus target) {
        if (target == null || isTerminal()) return false;
        if (target == CANCELLED) return true;
        return switch (this) {
            case RECEIVED -> target == AWAITING_APPROVAL;
            case AWAITING_APPROVAL -> target == IN_PROGRESS;
            case IN_PROGRESS -> target == QUALITY_CHECK;
            case QUALITY_CHECK -> Set.of(IN_PROGRESS, COMPLETED).contains(target);
            default -> false;
        };
    }
    public boolean isTerminal() { return this == COMPLETED || this == CANCELLED; }
}
