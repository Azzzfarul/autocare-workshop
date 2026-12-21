package rs.milutinovic.carservice.vehicle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ExpiryStatusTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 20);

    @ParameterizedTest(name = "{0} days from today is {1}")
    @CsvSource({"-1, EXPIRED", "0, DUE_SOON", "30, DUE_SOON", "31, OK"})
    void statusAtTheBoundaries(int days, ExpiryStatus expected) {
        assertThat(ExpiryStatus.of(TODAY.plusDays(days), TODAY)).isEqualTo(expected);
    }

    @Test
    void missingDate_isNotRecorded_andRaisesNoAlert() {
        assertThat(ExpiryStatus.of(null, TODAY)).isEqualTo(ExpiryStatus.NOT_RECORDED);
        assertThat(ExpiryStatus.NOT_RECORDED.needsAttention()).isFalse();
    }
}
