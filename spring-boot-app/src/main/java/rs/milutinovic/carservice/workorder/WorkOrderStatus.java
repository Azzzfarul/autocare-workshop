package rs.milutinovic.carservice.workorder;

import java.util.Set;

public enum WorkOrderStatus {
    RECEIVED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    private static final Set<WorkOrderStatus> RECEIVED_NEXT = Set.of(IN_PROGRESS, CANCELLED);
    private static final Set<WorkOrderStatus> IN_PROGRESS_NEXT = Set.of(COMPLETED, CANCELLED);

    /**
     * Whether moving from this status to {@code target} is a legal transition.
     * COMPLETED and CANCELLED are terminal: no further transitions are allowed.
     */
    public boolean canTransitionTo(WorkOrderStatus target) {
        return switch (this) {
            case RECEIVED -> RECEIVED_NEXT.contains(target);
            case IN_PROGRESS -> IN_PROGRESS_NEXT.contains(target);
            case COMPLETED, CANCELLED -> false;
        };
    }

    public boolean isTerminal() {
        return this == COMPLETED || this == CANCELLED;
    }
}
