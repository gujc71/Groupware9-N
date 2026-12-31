package gu.schedule;

import java.time.LocalDate;
import java.util.List;

/**
 * 달력에 표시하는 하루와 그날의 일정. cddayofweek: 일요일=1
 */
public record CalendarVO(String cddate, int cddd, int cddayofweek, List<ScheduleDetailVO> list) {

    public CalendarVO(LocalDate date, List<ScheduleDetailVO> list) {
        this(date.toString(), date.getDayOfMonth(), date.getDayOfWeek().getValue() % 7 + 1, list);
    }
}
