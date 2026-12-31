package gu.attend;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * 회계연도 기준 연차. 입사 첫 1년은 한 달에 1일, 다음 해는 근무한 날의 비율, 그 뒤는 15일부터 2년마다 1일씩 늘어난다.
 */
class LeaveTest {

    @ParameterizedTest(name = "입사 {0}, {1}년: {2}일")
    @DisplayName("연차 부여 일수")
    @CsvSource({
            "2020-01-01, 2021, 15",
            "2020-01-01, 2023, 16",
            "2020-01-01, 2025, 17",
            "1990-01-01, 2026, 25",         // 최대 25일
            "2024-07-01, 2026, 15",
            "2026-07-01, 2025, 0",          // 입사 전
    })
    void basicLeave(LocalDate hire, int year, String days) {
        assertDays(days, AttendSvc.basicLeave(hire, year, LocalDate.of(year, 12, 31)));
    }

    @ParameterizedTest(name = "{0}까지 {1}일")
    @DisplayName("입사한 해에는 한 달을 채울 때마다 1일")
    @CsvSource({"2026-03-01, 0", "2026-03-15, 1", "2026-12-31, 10"})
    void firstYear(LocalDate today, String days) {
        assertDays(days, AttendSvc.basicLeave(LocalDate.of(2026, 2, 15), 2026, today));
    }

    private static void assertDays(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), () -> "expected " + expected + " but was " + actual);
    }
}
