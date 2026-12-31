package gu.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 외부 캘린더(.ics) 읽기.
 */
class IcalTest {

    private static ScheduleVO read(String... lines) {
        String ics = "BEGIN:VCALENDAR\r\nBEGIN:VEVENT\r\n" + String.join("\r\n", lines) + "\r\nEND:VEVENT\r\nEND:VCALENDAR\r\n";
        List<Map<String, String>> events = IcalSvc.parse(ics);
        assertEquals(1, events.size());
        return IcalSvc.toSchedule(events.get(0));
    }

    @Test
    @DisplayName("종일 일정의 종료일은 포함하지 않는다")
    void allday() {
        ScheduleVO schedule = read("SUMMARY:워크숍", "DTSTART;VALUE=DATE:20261224", "DTEND;VALUE=DATE:20261226");
        assertEquals("Y", schedule.getSsallday());
        assertEquals("2026-12-24", schedule.getSsstartdate());
        assertEquals("2026-12-25", schedule.getSsenddate());
    }

    @Test
    @DisplayName("줄이 나뉜 제목과 이스케이프한 글자를 되돌린다")
    void folded() {
        assertEquals("회의, 1차 준비", read("SUMMARY:회의\\, 1차", "  준비", "DTSTART:20261224T090000").getSstitle());
    }

    @Test
    @DisplayName("기간(DURATION)으로 종료 시각을 구하고, 알림(VALARM) 안의 값은 무시한다")
    void duration() {
        ScheduleVO schedule = read("SUMMARY:회의", "DTSTART:20261224T233000", "DURATION:PT1H", "BEGIN:VALARM", "DESCRIPTION:알림", "END:VALARM");
        assertEquals("2026-12-25", schedule.getSsenddate());
        assertEquals("00", schedule.getSsendhour());
        assertEquals("30", schedule.getSsendminute());
        assertEquals("", schedule.getSscontents());
    }

    @Test
    @DisplayName("제목이 없거나 길어도 가져온다")
    void title() {
        assertEquals("(제목 없음)", read("DTSTART:20261224T090000").getSstitle());
        assertEquals(50, read("SUMMARY:" + "가".repeat(80), "DTSTART:20261224T090000").getSstitle().length());
    }
}
