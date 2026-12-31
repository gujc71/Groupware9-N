package gu.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 반복 일정을 날짜로 펼친다.
 */
class RepeatTest {

    private static List<String> dates(String type, String option, String start, String end) {
        ScheduleVO param = new ScheduleVO();
        param.setSsrepeattype(type);
        param.setSsrepeatoption(option);
        param.setSsstartdate(start);
        param.setSsenddate("1".equals(type) ? end : start);
        param.setSsrepeatend(end);
        return ScheduleSvc.getDates(param);
    }

    @Test
    @DisplayName("반복 없음: 시작일부터 종료일까지. 해가 바뀌어도 이어진다")
    void none() {
        assertEquals(List.of("2026-12-30", "2026-12-31", "2027-01-01"), dates("1", null, "2026-12-30", "2027-01-01"));
    }

    @Test
    @DisplayName("매주: 고른 요일만 (일요일 0)")
    void weekly() {
        assertEquals(List.of("2026-12-06", "2026-12-07", "2026-12-13", "2026-12-14"), dates("2", "0,1", "2026-12-01", "2026-12-14"));
    }

    @Test
    @DisplayName("매월: 시작일보다 앞선 날짜는 넣지 않는다")
    void monthly() {
        assertEquals(List.of("2026-02-10", "2026-03-10"), dates("3", "10", "2026-01-15", "2026-03-31"));
    }

    @Test
    @DisplayName("매일")
    void daily() {
        assertEquals(List.of("2028-02-28", "2028-02-29", "2028-03-01"), dates("4", null, "2028-02-28", "2028-03-01"));
    }

    @Test
    @DisplayName("매년: 2월 29일은 평년에 28일, 다음 윤년에는 다시 29일")
    void yearly() {
        assertEquals(List.of("2024-02-29", "2025-02-28", "2026-02-28", "2027-02-28", "2028-02-29"), dates("5", null, "2024-02-29", "2028-12-31"));
    }

    @Test
    @DisplayName("종료일이 시작일보다 빠르면 날짜가 없다")
    void reversed() {
        assertEquals(List.of(), dates("4", null, "2026-02-10", "2026-02-01"));
    }
}
