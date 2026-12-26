package rs.milutinovic.carservice.workorder;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static rs.milutinovic.carservice.workorder.WorkOrderStatus.*;

class WorkOrderStatusTest {

    @ParameterizedTest
    @CsvSource({
            "RECEIVED, IN_PROGRESS, false",
            "RECEIVED, AWAITING_APPROVAL, true",
            "AWAITING_APPROVAL, IN_PROGRESS, true",
            "IN_PROGRESS, QUALITY_CHECK, true",
            "QUALITY_CHECK, COMPLETED, true",
            "RECEIVED, CANCELLED, true",
            "RECEIVED, COMPLETED, false",
            "IN_PROGRESS, COMPLETED, false",
            "IN_PROGRESS, CANCELLED, true",
            "IN_PROGRESS, RECEIVED, false",
            "COMPLETED, IN_PROGRESS, false",
            "COMPLETED, CANCELLED, false",
            "CANCELLED, RECEIVED, false",
            "CANCELLED, IN_PROGRESS, false"
    })
    void transitionMatrix(WorkOrderStatus from, WorkOrderStatus to, boolean expected) {
        assertThat(from.canTransitionTo(to)).isEqualTo(expected);
    }

    @Test
    void terminalStatusesAllowNoFurtherTransitions() {
        for (WorkOrderStatus target : WorkOrderStatus.values()) {
            assertThat(COMPLETED.canTransitionTo(target)).isFalse();
            assertThat(CANCELLED.canTransitionTo(target)).isFalse();
        }
    }

    @Test
    void isTerminalReflectsCompletedAndCancelledOnly() {
        assertThat(RECEIVED.isTerminal()).isFalse();
        assertThat(IN_PROGRESS.isTerminal()).isFalse();
        assertThat(COMPLETED.isTerminal()).isTrue();
        assertThat(CANCELLED.isTerminal()).isTrue();
    }
}
