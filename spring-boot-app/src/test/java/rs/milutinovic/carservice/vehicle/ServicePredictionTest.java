package rs.milutinovic.carservice.vehicle;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ServicePredictionTest {

    private static final LocalDate JAN_1 = LocalDate.of(2026, 1, 1);

    private static MileageReading reading(int km, LocalDate date, boolean service) {
        return MileageReading.builder().km(km).date(date).service(service).build();
    }

    @Test
    void noReadings_countsSixMonthsFromRegistration() {
        ServicePrediction p = ServicePrediction.of(List.of(), JAN_1);
        assertThat(p).isEqualTo(new ServicePrediction(LocalDate.of(2026, 7, 1), null, null, false));
    }

    @Test
    void oneReading_usesTheTimeRuleOnly() {
        ServicePrediction p = ServicePrediction.of(List.of(reading(5_000, JAN_1, true)), JAN_1.minusYears(1));
        assertThat(p).isEqualTo(new ServicePrediction(LocalDate.of(2026, 7, 1), 15_000, null, false));
    }

    @Test
    void heavyUse_isDueByMileage() {
        // 100 km a day: 10,000 km are reached 100 days after the service
        ServicePrediction p = ServicePrediction.of(
                List.of(reading(20_000, JAN_1, true), reading(25_000, JAN_1.plusDays(50), false)), JAN_1);
        assertThat(p).isEqualTo(new ServicePrediction(JAN_1.plusDays(100), 30_000, 100.0, true));
    }

    @Test
    void lightUse_isDueByTime() {
        ServicePrediction p = ServicePrediction.of(
                List.of(reading(20_000, JAN_1, true), reading(20_500, JAN_1.plusDays(50), false)), JAN_1);
        assertThat(p.dueDate()).isEqualTo(LocalDate.of(2026, 7, 1));
        assertThat(p.byMileage()).isFalse();
    }

    @Test
    void countsFromTheLastServiceNotTheFirst() {
        ServicePrediction p = ServicePrediction.of(List.of(reading(10_000, JAN_1, true),
                reading(20_000, JAN_1.plusDays(100), true), reading(21_000, JAN_1.plusDays(110), false)), JAN_1);
        assertThat(p.dueKm()).isEqualTo(30_000);
        assertThat(p.dueDate()).isEqualTo(JAN_1.plusDays(200));
    }

    @Test
    void alreadyPastTheInterval_isDueOnTheLastReading() {
        ServicePrediction p = ServicePrediction.of(
                List.of(reading(0, JAN_1, true), reading(12_000, JAN_1.plusDays(60), false)), JAN_1);
        assertThat(p.dueDate()).isEqualTo(JAN_1.plusDays(60));
        assertThat(p.overdue()).isTrue();
    }

    @Test
    void carThatDidNotMove_orReadingsOnOneDay_useTheTimeRule() {
        assertThat(ServicePrediction.of(List.of(reading(100, JAN_1, false), reading(100, JAN_1.plusDays(9), false)), JAN_1)
                .kmPerDay()).isNull();
        assertThat(ServicePrediction.of(List.of(reading(100, JAN_1, false), reading(180, JAN_1, false)), JAN_1)
                .kmPerDay()).isNull();
    }
}
