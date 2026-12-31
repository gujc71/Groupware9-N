package gu.schedule;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import gu.common.Field3VO;
import gu.common.UserError;

/**
 * 외부 캘린더 연동(iCalendar, RFC 5545). 구독 주소로 일정을 내보내고 .ics 파일을 개인 일정으로 가져온다.
 */
@Service
public class IcalSvc {
    static final int MAX_SIZE = 2 * 1024 * 1024;
    static final int MAX_EVENT = 1000;
    static final int REPEAT_YEARS = 3;          // 끝이 없는 반복은 3년까지 가져온다
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final List<String> WEEKS = List.of("SU", "MO", "TU", "WE", "TH", "FR", "SA");

    private final ScheduleMapper scheduleMapper;
    private final ScheduleSvc scheduleSvc;

    public IcalSvc(ScheduleMapper scheduleMapper, ScheduleSvc scheduleSvc) {
        this.scheduleMapper = scheduleMapper;
        this.scheduleSvc = scheduleSvc;
    }

    /* =============================================================== 내보내기 */

    public String selectKey(String userno) {
        return scheduleMapper.selectIcalKey(userno);
    }

    public void updateKey(String userno, boolean use) {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        scheduleMapper.updateIcalKey(new Field3VO(userno, use ? HexFormat.of().formatHex(bytes) : null, null));
    }

    /**
     * 사용자가 볼 수 있는 일정(6개월 전 ~ 1년 뒤). 키가 맞지 않으면 null
     */
    public String makeFeed(String key) {
        String userno = key == null || key.length() < 40 ? null : scheduleMapper.selectIcalUser(key);
        if (userno == null) {
            return null;
        }
        List<ScheduleVO> list = scheduleMapper.selectIcalList(userno);
        StringBuilder sb = new StringBuilder();
        line(sb, "BEGIN:VCALENDAR");
        line(sb, "VERSION:2.0");
        line(sb, "PRODID:-//groupware9//calendar//KO");
        line(sb, "X-WR-CALNAME:그룹웨어 일정");
        String stamp = TIME.format(Instant.now().atOffset(ZoneOffset.UTC)) + "Z";
        for (ScheduleVO schedule : list) {
            String[] dates = schedule.getSddate().split(",");
            if (ScheduleSvc.isRepeat(schedule)) {
                for (String date : dates) {         // 빠진 회차가 있을 수 있으므로 날짜마다 내보낸다
                    event(sb, schedule, schedule.getSsno() + "-" + date, date, date, stamp);
                }
            } else {
                event(sb, schedule, schedule.getSsno(), schedule.getSsstartdate(), schedule.getSsenddate(), stamp);
            }
        }
        line(sb, "END:VCALENDAR");
        return sb.toString();
    }

    private static void event(StringBuilder sb, ScheduleVO schedule, String uid, String start, String end, String stamp) {
        line(sb, "BEGIN:VEVENT");
        line(sb, "UID:" + uid + "@groupware9");
        line(sb, "DTSTAMP:" + stamp);
        if ("Y".equals(schedule.getSsallday())) {
            line(sb, "DTSTART;VALUE=DATE:" + DATE.format(LocalDate.parse(start)));
            line(sb, "DTEND;VALUE=DATE:" + DATE.format(LocalDate.parse(end).plusDays(1)));
        } else {
            line(sb, "DTSTART:" + utc(ScheduleSvc.toTime(start, schedule.getSsstarthour(), schedule.getSsstartminute())));
            line(sb, "DTEND:" + utc(ScheduleSvc.toTime(end, schedule.getSsendhour(), schedule.getSsendminute())));
        }
        line(sb, "SUMMARY:" + escape(schedule.getSstitle()));
        if (schedule.getSsplace() != null && !schedule.getSsplace().isEmpty()) {
            line(sb, "LOCATION:" + escape(schedule.getSsplace()));
        }
        if (schedule.getSscontents() != null && !schedule.getSscontents().isEmpty()) {
            line(sb, "DESCRIPTION:" + escape(schedule.getSscontents()));
        }
        line(sb, "END:VEVENT");
    }

    private static String utc(LocalDateTime time) {
        return TIME.format(time.atZone(ZoneId.systemDefault()).withZoneSameInstant(ZoneOffset.UTC)) + "Z";
    }

    private static String escape(String str) {
        return str == null ? "" : str.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\r", "").replace("\n", "\\n");
    }

    /**
     * 한 줄은 75바이트까지. 넘으면 다음 줄을 공백으로 시작해서 잇는다.
     */
    private static void line(StringBuilder sb, String str) {
        int bytes = 0;
        for (int i = 0; i < str.length(); i += Character.charCount(str.codePointAt(i))) {
            String ch = Character.toString(str.codePointAt(i));
            int size = ch.getBytes(StandardCharsets.UTF_8).length;
            if (bytes + size > 73) {
                sb.append("\r\n ");
                bytes = 0;
            }
            sb.append(ch);
            bytes += size;
        }
        sb.append("\r\n");
    }

    /* =============================================================== 가져오기 */

    /**
     * .ics의 일정을 개인 일정으로 저장한다. 이미 있는 일정(제목과 시작 시각이 같은 것)은 건너뛴다. 결과 문구를 반환
     */
    public String importFile(String userno, String ics) {
        List<Map<String, String>> events = parse(ics);
        if (events.isEmpty()) {
            throw new UserError("일정이 없거나 iCalendar 파일이 아닙니다.");
        }
        if (events.size() > MAX_EVENT) {
            throw new UserError("한 번에 " + MAX_EVENT + "개까지 가져올 수 있습니다.");
        }
        int count = 0;
        int same = 0;
        int fail = 0;
        int single = 0;
        for (Map<String, String> event : events) {
            try {
                ScheduleVO schedule = toSchedule(event);
                schedule.setUserno(userno);
                if (scheduleMapper.selectSameSchedule(schedule) > 0) {
                    same++;
                    continue;
                }
                if (event.containsKey("RRULE") && !ScheduleSvc.isRepeat(schedule)) {
                    single++;
                }
                scheduleSvc.insertSchedule(schedule);
                count++;
            } catch (UserError | DateTimeException | NumberFormatException ex) {
                fail++;
            }
        }
        return count + "개의 일정을 가져왔습니다." + (same > 0 ? "\n이미 있는 일정 " + same + "개는 건너뛰었습니다." : "")
                + (single > 0 ? "\n지원하지 않는 반복 규칙 " + single + "개는 첫 일정만 가져왔습니다." : "")
                + (fail > 0 ? "\n날짜를 읽을 수 없는 일정 " + fail + "개는 가져오지 못했습니다." : "");
    }

    /**
     * VEVENT마다 {이름: 값}. DTSTART와 DTEND의 속성은 "이름;" 키에 담는다.
     */
    static List<Map<String, String>> parse(String ics) {
        List<Map<String, String>> list = new ArrayList<Map<String, String>>();
        Map<String, String> event = null;
        int inner = 0;      // VALARM처럼 일정 안에 있는 구성 요소
        for (String line : ics.replace("\uFEFF", "").replaceAll("\r?\n[ \t]", "").split("\r?\n")) {
            if ("BEGIN:VEVENT".equalsIgnoreCase(line.trim())) {
                event = new HashMap<String, String>();
                inner = 0;
            } else if ("END:VEVENT".equalsIgnoreCase(line.trim())) {
                if (event != null) {
                    list.add(event);
                }
                event = null;
            } else if (event != null) {
                if (line.toUpperCase().startsWith("BEGIN:")) {
                    inner++;
                } else if (line.toUpperCase().startsWith("END:")) {
                    inner--;
                } else if (inner == 0) {
                    int colon = colon(line);
                    if (colon > 0) {
                        String[] name = line.substring(0, colon).split(";", 2);
                        event.putIfAbsent(name[0].toUpperCase(), line.substring(colon + 1).trim());
                        event.putIfAbsent(name[0].toUpperCase() + ";", name.length > 1 ? name[1] : "");
                    }
                }
            }
        }
        return list;
    }

    /**
     * 이름과 값을 나누는 콜론. 따옴표 안의 콜론은 속성의 값이다.
     */
    private static int colon(String line) {
        boolean quote = false;
        for (int i = 0; i < line.length(); i++) {
            if (line.charAt(i) == '"') {
                quote = !quote;
            } else if (line.charAt(i) == ':' && !quote) {
                return i;
            }
        }
        return -1;
    }

    static ScheduleVO toSchedule(Map<String, String> event) {
        boolean allday = event.getOrDefault("DTSTART", "").matches("\\d{8}");
        LocalDateTime start = toTime(event.get("DTSTART"), event.get("DTSTART;"));
        LocalDateTime end = event.containsKey("DTEND") ? toTime(event.get("DTEND"), event.get("DTEND;"))
                : event.containsKey("DURATION") ? start.plus(duration(event.get("DURATION"))) : allday ? start.plusDays(1) : start;
        if (allday) {
            end = end.isAfter(start) ? end.minusDays(1) : start;       // 종료일은 포함되지 않는다
        } else if (end.isBefore(start)) {
            end = start;
        }
        ScheduleVO schedule = new ScheduleVO();
        schedule.setSstitle(cut(unescape(event.get("SUMMARY")), 50, "(제목 없음)"));
        schedule.setSsplace(cut(unescape(event.get("LOCATION")), 100, null));
        schedule.setSscontents(cut(unescape(event.get("DESCRIPTION")), 4000, ""));
        schedule.setSstype("1");
        schedule.setSsisopen("N");
        schedule.setSsallday(allday ? "Y" : "N");
        schedule.setSsstartdate(start.toLocalDate().toString());
        schedule.setSsenddate(end.toLocalDate().toString());
        schedule.setSsstarthour(allday ? "00" : String.format("%02d", start.getHour()));
        schedule.setSsstartminute(allday ? "00" : String.format("%02d", start.getMinute()));
        schedule.setSsendhour(allday ? "24" : String.format("%02d", end.getHour()));
        schedule.setSsendminute(allday ? "00" : String.format("%02d", end.getMinute()));
        schedule.setSsrepeattype("1");
        if (event.containsKey("RRULE") && start.toLocalDate().equals(end.toLocalDate()) && (allday || start.isBefore(end))) {
            setRepeat(schedule, event.get("RRULE"), start.toLocalDate());
        }
        return schedule;
    }

    /**
     * 간격이 1인 매일, 매주(여러 요일), 매월(같은 날), 매년 반복만 옮긴다. 그 밖의 규칙은 첫 일정만 가져온다.
     */
    private static void setRepeat(ScheduleVO schedule, String rrule, LocalDate start) {
        Map<String, String> rule = Stream.of(rrule.toUpperCase().split(";")).map(s -> s.split("=", 2)).filter(a -> a.length == 2)
                .collect(Collectors.toMap(a -> a[0], a -> a[1], (a, b) -> a));
        String freq = rule.getOrDefault("FREQ", "");
        List<String> days = rule.containsKey("BYDAY") ? List.of(rule.get("BYDAY").split(",")) : List.of();
        boolean weekly = "WEEKLY".equals(freq);
        if (!rule.getOrDefault("INTERVAL", "1").equals("1") || rule.containsKey("BYSETPOS") || (!weekly && !days.isEmpty())
                || !WEEKS.containsAll(days) || !rule.getOrDefault("BYMONTHDAY", String.valueOf(start.getDayOfMonth())).equals(String.valueOf(start.getDayOfMonth()))) {
            return;
        }
        switch (freq) {
            case "DAILY":
                schedule.setSsrepeattype("4");
                break;
            case "WEEKLY":
                schedule.setSsrepeattype("2");
                schedule.setSsrepeatoption(days.isEmpty() ? String.valueOf(start.getDayOfWeek().getValue() % 7)
                        : days.stream().map(day -> String.valueOf(WEEKS.indexOf(day))).sorted().collect(Collectors.joining(",")));
                break;
            case "MONTHLY":
                schedule.setSsrepeattype("3");
                schedule.setSsrepeatoption(String.format("%02d", start.getDayOfMonth()));
                break;
            case "YEARLY":
                schedule.setSsrepeattype("5");
                break;
            default:
                return;
        }
        LocalDate end = start.plusYears("YEARLY".equals(freq) ? 30 : REPEAT_YEARS);
        if (rule.containsKey("UNTIL")) {
            LocalDate until = toTime(rule.get("UNTIL"), "").toLocalDate();
            end = until.isBefore(end) ? until : end;
        }
        schedule.setSsrepeatend(end.toString());
        if (rule.containsKey("COUNT")) {        // 횟수는 종료일로 바꾼다
            List<String> dates = ScheduleSvc.getDates(schedule);
            int count = Integer.parseInt(rule.get("COUNT"));
            if (count > 0 && count < dates.size()) {
                schedule.setSsrepeatend(dates.get(count - 1));
            }
        }
    }

    /**
     * 서버의 시간대로 바꾼다. 시간대가 없거나 모르는 이름이면 적힌 시각을 그대로 쓴다.
     */
    private static LocalDateTime toTime(String value, String attrs) {
        if (value == null) {
            throw new DateTimeException("no date");
        }
        if (value.matches("\\d{8}")) {
            return LocalDate.parse(value, DATE).atStartOfDay();
        }
        if (value.endsWith("Z")) {
            return LocalDateTime.parse(value.substring(0, value.length() - 1), TIME).atOffset(ZoneOffset.UTC).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        }
        LocalDateTime time = LocalDateTime.parse(value, TIME);
        for (String attr : attrs.split(";")) {
            if (attr.toUpperCase().startsWith("TZID=")) {
                try {
                    return time.atZone(ZoneId.of(attr.substring(5).replace("\"", ""))).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
                } catch (DateTimeException ex) {
                    return time;
                }
            }
        }
        return time;
    }

    private static Duration duration(String value) {
        return value.matches("P\\d+W") ? Duration.ofDays(7L * Integer.parseInt(value.substring(1, value.length() - 1))) : Duration.parse(value);
    }

    private static String unescape(String str) {
        return str == null ? null : str.replaceAll("\\\\[nN]", "\n").replaceAll("\\\\([,;\\\\])", "$1");
    }

    private static String cut(String str, int max, String empty) {
        return str == null || str.isBlank() ? empty : str.length() > max ? str.substring(0, max) : str;
    }
}
