package gu.reserve;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import gu.common.UserError;

class ReserveTest {
    private static final LocalDateTime BASE = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);

    private static void check(String start, String end) {
        ReserveVO param = new ReserveVO();
        param.setRvstart(start);
        param.setRvend(end);
        ReserveSvc.checkPeriod(param);
    }

    @Test
    @DisplayName("예약 시간: 거꾸로이거나, 지났거나, 너무 길거나, 형식이 다르면 안내한다")
    void period() {
        assertDoesNotThrow(() -> check(BASE.toString(), BASE.plusHours(1).toString()));
        assertThrows(UserError.class, () -> check(BASE.toString(), BASE.toString()));
        assertThrows(UserError.class, () -> check(BASE.minusDays(3).toString(), BASE.minusDays(2).toString()));
        assertThrows(UserError.class, () -> check(BASE.toString(), BASE.plusYears(1).toString()));
        assertThrows(UserError.class, () -> check(null, "내일"));
    }
}
