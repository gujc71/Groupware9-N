package gu.common;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

/**
 * 첫 화면의 주간 달력에 표시하는 하루. week: 요일(월, 화 ...)
 */
public record DateVO(int month, int day, String date, String week, boolean istoday, List<?> list) {

    public DateVO(LocalDate date, List<?> list) {
        this(date.getMonthValue(), date.getDayOfMonth(), date.toString(), date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.KOREAN),
                date.equals(LocalDate.now()), list);
    }
}
