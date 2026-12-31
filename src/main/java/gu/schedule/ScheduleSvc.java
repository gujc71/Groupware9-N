package gu.schedule;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import gu.common.Field3VO;
import gu.common.SearchVO;
import gu.common.TtlCache;
import gu.common.UserError;
import gu.etc.AlertSvc;
import gu.reserve.ReserveSvc;
import gu.reserve.ResourceVO;

@Service
public class ScheduleSvc {
    static final int BATCH = 500;       // 한 번에 저장할 날짜 수
    static final int MAX_DATES = 2000;  // 일정 하나의 날짜 수
    static final int MAX_ATTENDEE = 100;
    static final String ALERT = "일정";

    private final ScheduleMapper scheduleMapper;    
    private final AlertSvc alertSvc;
    private final ReserveSvc reserveSvc;

    public ScheduleSvc(ScheduleMapper scheduleMapper, AlertSvc alertSvc, ReserveSvc reserveSvc) {
        this.scheduleMapper = scheduleMapper;
        this.alertSvc = alertSvc;
        this.reserveSvc = reserveSvc;
    }

    private final TtlCache<String, List<ScheduleDetailVO>> holidayCache = new TtlCache<String, List<ScheduleDetailVO>>(600);
    
    public List<?> selectCalendar(MonthVO param, String userno) {
        YearMonth ym = YearMonth.of(Integer.parseInt(param.getYear()), Integer.parseInt(param.getMonth()));
        Map<String, List<ScheduleDetailVO>> schedules = selectScheduleByDate(userno, ym.atDay(1).toString(), ym.atEndOfMonth().toString(), param.getScope());
        return ym.atDay(1).datesUntil(ym.plusMonths(1).atDay(1)).map(date -> new CalendarVO(date, schedules.get(date.toString()))).toList();
    }

    /**
     * 날짜의 공휴일과 기념일. 연도가 지정된 것(음력, 대체공휴일)은 그 해에만 해당한다.
     */
    public List<ScheduleDetailVO> selectHoliday(LocalDate date) {
        String monthday = date.toString().substring(5);
        List<ScheduleDetailVO> holidays = holidayCache.get("all", () -> scheduleMapper.selectHolidayList());
        return holidays.stream().filter(h -> monthday.equals(h.getSddate()) && (h.getShyear() == null || h.getShyear() == date.getYear()))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * 쉬는 날의 이름. 근무일이면 null, 주말은 빈 글자
     */
    public String getDayOff(LocalDate date) {
        for (ScheduleDetailVO holiday : selectHoliday(date)) {
            if ("RED".equalsIgnoreCase(holiday.getFontcolor())) {
                return holiday.getSstitle();
            }
        }
        return date.getDayOfWeek().getValue() >= 6 ? "" : null;
    }

    /**
     * 기간(yyyy-MM-dd)의 날짜별 공휴일과 일정. 공휴일이 먼저 나온다.
     * scope: 공개 범위(Y 회사, D 부서, N 개인). 없으면 전체
     */
    public Map<String, List<ScheduleDetailVO>> selectScheduleByDate(String userno, String from, String to, String scope) {
        Map<String, String> param = new HashMap<String, String>();
        param.put("userno", userno);
        param.put("from", from);
        param.put("to", to);
        param.put("scope", scope);
        List<ScheduleDetailVO> schedules = scheduleMapper.selectScheduleListForCalendar(param);

        Map<String, List<ScheduleDetailVO>> ret = new HashMap<String, List<ScheduleDetailVO>>();
        LocalDate end = LocalDate.parse(to);
        for (LocalDate date = LocalDate.parse(from); !date.isAfter(end); date = date.plusDays(1)) {
            ret.put(date.toString(), selectHoliday(date));
        }
        for (ScheduleDetailVO sch : schedules) {
            ret.get(sch.getSddate()).add(sch);
        }
        return ret;
    }
     
    /** 
     * 리스트.
     */
    public Integer selectScheduleCount(SearchVO param) {
        return scheduleMapper.selectScheduleCount(param);
    }
    
    public List<?> selectScheduleList(SearchVO param) {
        return scheduleMapper.selectScheduleList(param);
    }
    
    /**
     * 저장. 사용자가 고칠 수 있는 오류는 UserError(IllegalArgumentException)로 알린다.
     * userno는 새 일정의 작성자. 수정할 때는 작성자를 바꾸지 않는다. editor: 저장하는 사람(알림을 보낸 사람)
     */
    @Transactional
    public void insertSchedule(ScheduleVO param) {
        insertSchedule(param, param.getUserno());
    }

    @Transactional
    public void insertSchedule(ScheduleVO param, String editor) {
        boolean isNew = param.getSsno() == null || "".equals(param.getSsno());
        checkRepeat(param);
        List<String> dates = getDates(param);
        if (!isNew) {
            dates.removeAll(scheduleMapper.selectExceptList(param.getSsno()));
        }
        if (dates.isEmpty()) {     // 달력에 표시할 날짜가 없으면 저장하지 않는다
            throw new UserError("기간 안에 해당하는 날짜가 없습니다. 반복 요일(날짜)과 종료일을 확인해 주세요.");
        }
        if (dates.size() > MAX_DATES) {
            throw new UserError("날짜가 너무 많습니다. 반복 종료일을 앞당겨 주세요.");
        }
        ScheduleVO before = isNew ? null : selectScheduleOne(param);
        if (isNew) {
            scheduleMapper.insertSchedule(param);
        } else {
            scheduleMapper.updateSchedule(param);
        }
        scheduleMapper.deleteScheduleDetail(param.getSsno());

        List<ScheduleDetailVO> details = new ArrayList<ScheduleDetailVO>();
        for (String date : dates) {
            ScheduleDetailVO detail = new ScheduleDetailVO();
            detail.setSsno(param.getSsno());
            detail.setSdseq(details.size() + 1);
            detail.setSddate(date);
            detail.setSdhour(param.getSsstarthour());
            detail.setSdminute(param.getSsstartminute());
            if (isRepeat(param) || details.isEmpty()) {     // 여러 날에 걸친 일정은 첫날만 알린다
                detail.setFontcolor(alarmDate(param, date));    // ALARMDATE
            }
            details.add(detail);
        }
        for (int i = 0; i < details.size(); i += BATCH) {
            scheduleMapper.insertScheduleDetail(details.subList(i, Math.min(i + BATCH, details.size())));
        }
        if (param.getExceptno() != null && !"".equals(param.getExceptno())) {       // 한 회차만 떼어서 수정
            deleteDate(param.getExceptno(), param.getExceptdate());
        }
        saveAttendees(param, before, editor);
        if (param.getRsnos() != null) {
            reserveSvc.saveBySchedule(param.getSsno(), before == null ? param.getUserno() : before.getUserno(), split(param.getRsnos()),
                    getPeriods(param, dates), param.getSstitle());
        }
    }

    static boolean isRepeat(ScheduleVO param) {
        return !"1".equals(param.getSsrepeattype());
    }

    static List<String> split(String str) {
        return str == null ? List.of() : Arrays.stream(str.split(",")).map(String::trim).filter(s -> s.matches("\\d{1,9}")).distinct().toList();
    }

    /**
     * 시각. 24시는 다음 날 0시
     */
    static LocalDateTime toTime(String date, String hour, String minute) {
        return LocalDate.parse(date).atStartOfDay().plusMinutes(Integer.parseInt(hour) * 60L + Integer.parseInt(minute));
    }

    private static void checkRepeat(ScheduleVO param) {
        try {
            LocalDate.parse(param.getSsstartdate());
            LocalDate.parse(isRepeat(param) ? param.getSsrepeatend() : param.getSsenddate());
            if (isRepeat(param) && !toTime(param.getSsstartdate(), param.getSsstarthour(), param.getSsstartminute())
                    .isBefore(toTime(param.getSsstartdate(), param.getSsendhour(), param.getSsendminute()))) {
                throw new UserError("반복 일정은 같은 날에 끝나야 합니다. 종료 시간을 확인해 주세요.");
            }
        } catch (DateTimeException | NullPointerException | NumberFormatException ex) {
            throw new UserError("날짜와 시간을 확인해 주세요.");
        }
        if (param.getSsrepeattype() == null || !param.getSsrepeattype().matches("[1-5]")
                || ("2".equals(param.getSsrepeattype()) && !String.valueOf(param.getSsrepeatoption()).matches("[0-6](,[0-6])*"))
                || ("3".equals(param.getSsrepeattype()) && !String.valueOf(param.getSsrepeatoption()).matches("0?[1-9]|[12]\\d|3[01]"))) {
            throw new UserError("반복 요일(날짜)을 선택해 주세요.");
        }
    }

    /**
     * 미리 알릴 시각. 종일 일정은 오전 9시를 기준으로 한다. 이미 지났으면 null
     */
    private static String alarmDate(ScheduleVO param, String date) {
        if (param.getSsalarm() == null) {
            return null;
        }
        LocalDateTime start = "Y".equals(param.getSsallday()) ? toTime(date, "9", "0") : toTime(date, param.getSsstarthour(), param.getSsstartminute());
        LocalDateTime alarm = start.minusMinutes(param.getSsalarm());
        return alarm.isBefore(LocalDateTime.now()) ? null : alarm.toString();
    }

    /**
     * 자원을 예약할 시간. 반복 일정은 날짜마다 하나
     */
    private static List<LocalDateTime[]> getPeriods(ScheduleVO param, List<String> dates) {
        if (!isRepeat(param)) {
            return List.<LocalDateTime[]>of(new LocalDateTime[] {toTime(param.getSsstartdate(), param.getSsstarthour(), param.getSsstartminute()),
                    toTime(param.getSsenddate(), param.getSsendhour(), param.getSsendminute())});
        }
        return dates.stream().map(date -> new LocalDateTime[] {toTime(date, param.getSsstarthour(), param.getSsstartminute()),
                toTime(date, param.getSsendhour(), param.getSsendminute())}).toList();
    }

    /**
     * 일정이 표시될 날짜들(yyyy-MM-dd).
     */
    static List<String> getDates(ScheduleVO param) {
        LocalDate from = LocalDate.parse(param.getSsstartdate());
        LocalDate to = LocalDate.parse(isRepeat(param) ? param.getSsrepeatend() : param.getSsenddate());
        Stream<LocalDate> dates = to.isBefore(from) ? Stream.empty() : from.datesUntil(to.plusDays(1));
        switch (param.getSsrepeattype()) {
            case "2":   // 매주. 요일(일요일 0)을 콤마로 구분
                List<String> weeks = List.of(param.getSsrepeatoption().split(","));
                dates = dates.filter(date -> weeks.contains(String.valueOf(date.getDayOfWeek().getValue() % 7)));
                break;
            case "3":   // 매월
                dates = getMonthlyDates(from, to, Integer.parseInt(param.getSsrepeatoption())).stream();
                break;
            case "5":   // 매년. 2월 29일은 평년에 28일
                dates = Stream.iterate(0, i -> i + 1).map(from::plusYears).takeWhile(date -> !date.isAfter(to));
                break;
            default:    // 반복 없음(여러 날), 매일
        }
        return dates.map(LocalDate::toString).collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * 기간 안에서 매월 day일인 날짜들. 그 날이 없는 달(예: 2월 30일)은 말일로 한다.
     */
    static List<LocalDate> getMonthlyDates(LocalDate from, LocalDate to, int day) {
        List<LocalDate> list = new ArrayList<LocalDate>();
        for (YearMonth ym = YearMonth.from(from); !ym.isAfter(YearMonth.from(to)); ym = ym.plusMonths(1)) {
            LocalDate date = ym.atDay(Math.min(day, ym.lengthOfMonth()));
            if (!date.isBefore(from) && !date.isAfter(to)) list.add(date);
        }
        return list;
    }

    /**
     * 읽기.
     */
    public ScheduleVO selectScheduleOne(ScheduleVO param) {
        return scheduleMapper.selectScheduleOne(param);
    }
    
    public ScheduleVO selectScheduleOneForRead(ScheduleVO param) {
        return scheduleMapper.selectScheduleOneForRead(param);
    }
    /**
     * 삭제. 참석자에게 알리고 함께 예약한 자원을 취소한다. editor가 없으면 알리지 않는다.
     */
    @Transactional
    public void deleteSchedule(ScheduleVO param) {
        deleteSchedule(param, null);
    }

    @Transactional
    public void deleteSchedule(ScheduleVO param, String editor) {
        ScheduleVO schedule = selectScheduleOne(param);
        scheduleMapper.deleteSchedule(param);
        reserveSvc.deleteBySchedule(param.getSsno(), null);
        if (editor != null && schedule != null && !isPast(schedule)) {
            alertSvc.insertAlert(selectAttendeeNos(param.getSsno()), ALERT, "일정이 취소되었습니다: " + schedule.getSstitle(),
                    "scheduleList?view=day&date=" + schedule.getSsstartdate(), editor);
        }
    }

    private static boolean isPast(ScheduleVO param) {
        return (isRepeat(param) ? param.getSsrepeatend() : param.getSsenddate()).compareTo(LocalDate.now().toString()) < 0;
    }

    /**
     * 반복 일정에서 한 회차만 삭제한다. 남은 회차가 없으면 일정을 삭제한다.
     */
    @Transactional
    public void deleteScheduleDate(String ssno, String date, String editor) {
        ScheduleVO param = new ScheduleVO();
        param.setSsno(ssno);
        ScheduleVO schedule = selectScheduleOne(param);
        deleteDate(ssno, date);
        alertSvc.insertAlert(selectAttendeeNos(ssno), ALERT, date + " 일정이 취소되었습니다: " + schedule.getSstitle(), "scheduleList?view=day&date=" + date, editor);
    }

    private void deleteDate(String ssno, String date) {
        Field3VO param = new Field3VO(ssno, date, null);
        if (scheduleMapper.deleteDetailDate(param) == 0) {
            throw new UserError("해당하는 날짜의 일정이 없습니다.");
        }
        scheduleMapper.insertExcept(param);
        reserveSvc.deleteBySchedule(ssno, date);
        if (scheduleMapper.selectDetailCount(ssno) == 0) {
            ScheduleVO schedule = new ScheduleVO();
            schedule.setSsno(ssno);
            scheduleMapper.deleteSchedule(schedule);
        }
    }

    /* =============================================================== 참석자 */

    public List<AttendeeVO> selectAttendeeList(String ssno) {
        return scheduleMapper.selectAttendeeList(ssno);
    }

    private List<String> selectAttendeeNos(String ssno) {
        return selectAttendeeList(ssno).stream().filter(user -> !"2".equals(user.getSastatus())).map(AttendeeVO::getUserno).toList();
    }

    /**
     * 참석자를 바꾸고 알린다. 시간이 바뀌면 참석 여부를 다시 묻는다. attendees가 null이면 그대로 둔다.
     */
    private void saveAttendees(ScheduleVO param, ScheduleVO before, String editor) {
        if (param.getAttendees() == null) {
            return;
        }
        String ssno = param.getSsno();
        String owner = before == null ? param.getUserno() : before.getUserno();
        List<String> users = split(param.getAttendees()).stream().filter(no -> !no.equals(owner)).toList();
        if (users.size() > MAX_ATTENDEE) {
            throw new UserError("참석자는 " + MAX_ATTENDEE + "명까지 지정할 수 있습니다.");
        }
        List<String> olds = selectAttendeeList(ssno).stream().map(AttendeeVO::getUserno).toList();
        AttendeeVO attendee = new AttendeeVO();
        attendee.setSsno(ssno);
        for (String userno : olds) {
            if (!users.contains(userno)) {
                attendee.setUserno(userno);
                scheduleMapper.deleteAttendee(attendee);
            }
        }
        for (String userno : users) {
            attendee.setUserno(userno);
            scheduleMapper.insertAttendee(attendee);
        }
        if (isPast(param)) {
            return;
        }
        String when = " (" + param.getSsstartdate() + ("Y".equals(param.getSsallday()) ? "" : " " + param.getSsstarthour() + ":" + param.getSsstartminute()) + ")";
        String url = "scheduleRead?ssno=" + ssno;
        alertSvc.insertAlert(users.stream().filter(no -> !olds.contains(no)).toList(), ALERT, "참석 요청: " + param.getSstitle() + when, url, editor);
        if (before != null && !timeKey(before).equals(timeKey(param))) {
            scheduleMapper.updateAttendeeReset(ssno);
            alertSvc.insertAlert(users.stream().filter(olds::contains).toList(), ALERT, "시간이 바뀌었습니다: " + param.getSstitle() + when, url, editor);
        }
    }

    private static String timeKey(ScheduleVO param) {
        return String.join("/", param.getSsstartdate(), param.getSsstarthour(), param.getSsstartminute(), param.getSsendhour(), param.getSsendminute(), param.getSsrepeattype(),
                isRepeat(param) ? param.getSsrepeatend() + param.getSsrepeatoption() : param.getSsenddate());
    }

    /**
     * 참석 여부 회신. 참석자가 아니면 false
     */
    public boolean updateAttendeeReply(AttendeeVO param, String usernm) {
        if (scheduleMapper.updateAttendeeReply(param) == 0) {
            return false;
        }
        ScheduleVO schedule = new ScheduleVO();
        schedule.setSsno(param.getSsno());
        schedule = selectScheduleOne(schedule);
        alertSvc.insertAlert(List.of(schedule.getUserno()), ALERT, usernm + ("1".equals(param.getSastatus()) ? " 수락: " : " 거절: ") + schedule.getSstitle(),
                "scheduleRead?ssno=" + param.getSsno(), param.getUserno());
        return true;
    }

    /**
     * 하루 동안의 빈 시간 확인. 일정의 내용은 알려주지 않고 시간만 반환한다: [{name, blocks: [[시작분, 종료분]]}]
     */
    public List<Map<String, Object>> selectBusy(List<String> users, List<String> rsnos, LocalDate date, String ssno) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("users", users);
        param.put("date", date.toString());
        param.put("ssno", ssno);
        List<ScheduleDetailVO> details = scheduleMapper.selectBusyList(param);
        details.forEach(ScheduleSvc::setMinutes);
        List<Map<String, Object>> ret = new ArrayList<Map<String, Object>>();
        for (Field3VO user : scheduleMapper.selectUserNames(param)) {
            ret.add(Map.of("name", user.getField2(), "blocks", details.stream().filter(d -> d.getUserno().equals(user.getField1()))
                    .map(d -> List.of(d.getStartmin(), d.getEndmin())).toList()));
        }
        for (ResourceVO resource : reserveSvc.selectTimeTable(date)) {
            if (rsnos.contains(resource.getRsno())) {
                LocalDateTime day = date.atStartOfDay();
                ret.add(Map.of("name", resource.getRsname(), "blocks", resource.getList().stream().filter(r -> ssno == null || !ssno.equals(r.getSsno()))
                        .map(r -> List.of(minutes(day, LocalDateTime.parse(r.getRvstart())), minutes(day, LocalDateTime.parse(r.getRvend())))).toList()));
            }
        }
        return ret;
    }

    private static int minutes(LocalDateTime day, LocalDateTime time) {
        return (int) Math.max(0, Math.min(1440, Duration.between(day, time).toMinutes()));
    }

    /* =============================================================== 시간표(주간, 일간) */

    /**
     * 그 날의 시작과 종료(분). 여러 날에 걸친 일정은 첫날과 마지막 날만 시간이 있다.
     */
    static void setMinutes(ScheduleDetailVO detail) {
        boolean allday = "Y".equals(detail.getSsallday());
        boolean repeat = !"1".equals(detail.getSsrepeattype());
        boolean first = repeat || detail.getSddate().equals(detail.getSsstartdate());
        boolean last = repeat || detail.getSddate().equals(detail.getSsenddate());
        detail.setStartmin(allday || !first ? 0 : toInt(detail.getSsstarthour()) * 60 + toInt(detail.getSsstartminute()));
        detail.setEndmin(allday || !last ? 1440 : Math.max(detail.getStartmin() + 10, toInt(detail.getSsendhour()) * 60 + toInt(detail.getSsendminute())));
    }

    private static int toInt(String str) {
        return str == null || !str.matches("\\d{1,2}") ? 0 : Integer.parseInt(str);
    }

    /**
     * 하루의 일정에 시간표에서의 위치를 정한다. 겹치는 일정은 나란히 표시한다.
     */
    public static void setLanes(List<ScheduleDetailVO> list) {
        List<ScheduleDetailVO> timed = new ArrayList<ScheduleDetailVO>();
        for (ScheduleDetailVO detail : list) {
            if (detail.getSsno() != null) {
                setMinutes(detail);
                if (!isAllDay(detail)) {
                    timed.add(detail);
                }
            }
        }
        timed.sort(Comparator.comparingInt(ScheduleDetailVO::getStartmin).thenComparingInt(d -> -d.getEndmin()));
        List<ScheduleDetailVO> group = new ArrayList<ScheduleDetailVO>();      // 서로 겹쳐서 이어지는 일정들
        List<Integer> ends = new ArrayList<Integer>();                          // 줄마다 마지막 종료 시각
        int groupEnd = 0;
        for (ScheduleDetailVO detail : timed) {
            if (detail.getStartmin() >= groupEnd) {
                int lanes = ends.size();
                group.forEach(d -> d.setLanes(lanes));
                group.clear();
                ends.clear();
            }
            int lane = 0;
            while (lane < ends.size() && ends.get(lane) > detail.getStartmin()) {
                lane++;
            }
            if (lane == ends.size()) {
                ends.add(detail.getEndmin());
            } else {
                ends.set(lane, detail.getEndmin());
            }
            detail.setLane(lane);
            group.add(detail);
            groupEnd = Math.max(groupEnd, detail.getEndmin());
        }
        int lanes = ends.size();
        group.forEach(d -> d.setLanes(lanes));
    }

    /**
     * 시간표의 위쪽에 따로 표시할 일정.
     */
    static boolean isAllDay(ScheduleDetailVO detail) {
        return detail.getStartmin() == 0 && detail.getEndmin() == 1440;
    }

    /* =============================================================== 미리 알림 */

    @Scheduled(cron = "0 * * * * *")
    public void sendAlarm() {
        for (ScheduleDetailVO detail : scheduleMapper.selectAlarmList()) {
            if (scheduleMapper.updateAlarmDone(detail) == 0) {
                continue;
            }
            List<String> users = new ArrayList<String>(selectAttendeeNos(detail.getSsno()));
            users.add(detail.getUserno());
            String when = detail.getSddate().substring(5) + ("Y".equals(detail.getSsallday()) ? "" : " " + detail.getSdhour() + ":" + detail.getSdminute());
            alertSvc.insertAlert(users, ALERT, when + " " + detail.getSstitle(), "scheduleRead?ssno=" + detail.getSsno() + "&cddate=" + detail.getSddate(), null);
        }
    }

    /* =============================================================== 공휴일 관리 */

    /**
     * 매년 있는 날과 해당 연도의 날.
     */
    public List<HolidayVO> selectHolidayAdminList(int year) {
        return scheduleMapper.selectHolidayAdminList(year);
    }

    public void insertHoliday(HolidayVO param) {
        scheduleMapper.insertHoliday(param);
        holidayCache.clear();
    }

    public void deleteHoliday(String shno) {
        scheduleMapper.deleteHoliday(shno);
        holidayCache.clear();
    }

    public void clearHolidayCache() {
        holidayCache.clear();
    }
}
