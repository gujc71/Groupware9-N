package gu.admin.stat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import gu.admin.demo.DemoMapper;
import gu.attend.AttendSvc;
import gu.attend.AttendVO;
import gu.attend.LeaveSumVO;
import gu.reserve.ReserveSvc;
import gu.schedule.ScheduleSvc;
import gu.sign.SignSvc;

/**
 * 관리자 통계. 화면별 메서드가 화면(JSP)에 넘길 값을 모두 만든다.
 */
@Service
public class StatSvc {
    static final int DELAY_DAYS = SignSvc.DELAY_DAYS;            // 결재자가 받은 지 이만큼 지나면 지연
    static final int IDLE_DAYS = 90;            // 이만큼 로그인하지 않으면 미접속 계정
    static final int WARN_WEEK = 48 * 60;       // 주 근무 시간이 이 이상이면 주의(분)
    static final int TREND_DAYS = 30;           // 종합 현황의 추이

    private final DemoMapper demoMapper;
    private final StatMapper statMapper;
    private final AttendSvc attendSvc;
    private final ScheduleSvc scheduleSvc;

    public StatSvc(DemoMapper demoMapper, StatMapper statMapper, AttendSvc attendSvc, ScheduleSvc scheduleSvc) {
        this.demoMapper = demoMapper;
        this.statMapper = statMapper;
        this.attendSvc = attendSvc;
        this.scheduleSvc = scheduleSvc;
    }

    public boolean hasDemo() {
        Integer cnt = demoMapper.selectDemoCount();
        return cnt > 0;
    }

    /* =============================================================== 종합 현황 */

    /**
     * search의 기간은 최근 TREND_DAYS일
     */
    public Map<String, Object> selectMain(StatSearchVO search) {
        Map<String, Object> ret = new HashMap<String, Object>();
        List<AttendVO> users = statMapper.selectStatUserList(search);
        List<AttendVO> days = attendSvc.selectWorkUsers(users, LocalDate.now());
        ret.put("holiday", scheduleSvc.getDayOff(LocalDate.now()));
        ret.put("usercnt", days.size());
        ret.put("startcnt", days.stream().filter(day -> day.getStarttime() != null).count());
        ret.put("latecnt", days.stream().filter(AttendVO::getLate).count());
        ret.put("leavecnt", days.stream().filter(day -> day.getHoliday() == null && day.getLeave() != null).count());
        ret.put("nonecnt", days.stream().filter(day -> day.getHoliday() == null && day.getLeave() == null && day.getStarttime() == null).count());

        ret.put("todo", statMapper.selectStatTodo(search));

        List<LocalDate> dates = dates(search);
        ret.put("chart", Map.of("labels", dates.stream().map(LocalDate::toString).toList(),
                "login", fillDays(dates, statMapper.selectStatDayLogin(search), "cnt"),
                "sign", fillDays(dates, statMapper.selectStatDaySign(search), "cnt"),
                "board", fillDays(dates, statMapper.selectStatDayBoard(search), "cnt")));
        return ret;
    }

    private static List<LocalDate> dates(StatSearchVO search) {
        return search.fromDate().datesUntil(search.toDate().plusDays(1)).toList();
    }

    /**
     * 건수가 없는 날은 0으로 채운다.
     */
    private static List<Object> fillDays(List<LocalDate> dates, List<Map<String, Object>> rows, String key) {
        Map<Object, Object> map = new HashMap<Object, Object>();
        rows.forEach(row -> map.put(row.get("day"), row.get(key)));
        return dates.stream().map(date -> map.getOrDefault(date.toString(), 0)).toList();
    }

    private static List<String> months(StatSearchVO search) {
        return search.fromDate().withDayOfMonth(1).datesUntil(search.toDate().plusDays(1), java.time.Period.ofMonths(1))
                .map(date -> date.toString().substring(0, 7)).toList();
    }

    /* =============================================================== 전자결재 */

    public Map<String, Object> selectSign(StatSearchVO search) {
        Map<String, Object> ret = new HashMap<String, Object>();
        ret.put("sum", statMapper.selectStatSignSum(search));
        ret.put("typeList", statMapper.selectStatSignType(search));
        ret.put("deptList", statMapper.selectStatSignDept(search));
        ret.put("signerList", statMapper.selectStatSigner(search));
        ret.put("delayList", statMapper.selectStatSignDelay(search));

        // 문서가 없는 달도 표시한다
        List<String> months = months(search);
        Map<Object, Map<String, Object>> byMonth = statMapper.selectStatSignMonth(search).stream()
                .collect(Collectors.toMap(row -> row.get("ym"), row -> row));
        List<Map<String, Object>> monthList = new ArrayList<Map<String, Object>>();
        for (String month : months) {
            monthList.add(byMonth.getOrDefault(month, new HashMap<String, Object>(Map.of("ym", month, "cnt", 0, "donecnt", 0, "rejectcnt", 0, "ingcnt", 0))));
        }
        ret.put("monthList", monthList);

        List<Map<String, Object>> expenses = statMapper.selectStatExpense(search);
        Map<String, BigDecimal> monthAmount = sumAmount(expenses, "ym");
        List<Map<String, Object>> expenseDept = sumAmount(expenses, "name").entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .map(entry -> Map.<String, Object>of("name", entry.getKey(), "amount", entry.getValue())).toList();
        ret.put("expenseDeptList", expenseDept);
        ret.put("expenseSum", monthAmount.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add));

        ret.put("chart", Map.of("labels", months,
                "done", column(monthList, "donecnt"), "reject", column(monthList, "rejectcnt"), "ing", column(monthList, "ingcnt"),
                "amount", months.stream().map(month -> monthAmount.getOrDefault(month, BigDecimal.ZERO)).toList()));
        return ret;
    }

    private static List<Object> column(List<Map<String, Object>> rows, String key) {
        return rows.stream().map(row -> row.get(key)).toList();
    }

    private static Map<String, BigDecimal> sumAmount(List<Map<String, Object>> rows, String key) {
        return rows.stream().collect(Collectors.toMap(row -> row.get(key).toString(), row -> (BigDecimal) row.get("amount"), BigDecimal::add));
    }

    /* =============================================================== 근태, 연차 */

    /**
     * 부서 또는 월의 근태 합계
     */
    private static class WorkSum {
        private final Set<String> users = new HashSet<String>();
        private int late;
        private int noend;          // 퇴근 누락
        private int absent;
        private int edit;
        private int days;           // 근무 시간을 계산할 수 있는 날
        private long minutes;

        private void add(AttendVO day) {
            users.add(day.getUserno());
            late += day.getLate() ? 1 : 0;
            noend += day.getStarttime() != null && day.getEndtime() == null && !day.getWorking() ? 1 : 0;
            absent += day.getAbsent() ? 1 : 0;
            edit += day.getEditnm() != null ? 1 : 0;
            if (day.getMinutes() != null) {
                days++;
                minutes += day.getMinutes();
            }
        }

        private Map<String, Object> toMap(String key, String name) {
            Map<String, Object> ret = new HashMap<String, Object>();
            ret.put(key, name);
            ret.put("usercnt", users.size());
            ret.put("late", late);
            ret.put("noend", noend);
            ret.put("absent", absent);
            ret.put("edit", edit);
            ret.put("hours", days == 0 ? null : hours(minutes / (double) days));
            return ret;
        }
    }

    private static BigDecimal hours(double minutes) {
        return BigDecimal.valueOf(minutes / 60).setScale(1, RoundingMode.HALF_UP);
    }

    /**
     * 지금 재직 중인 직원의 근태. 오늘 이후는 계산하지 않는다.
     */
    public Map<String, Object> selectAttend(StatSearchVO search) {
        LocalDate today = LocalDate.now();
        LocalDate from = search.fromDate();
        LocalDate to = search.toDate().isAfter(today) ? today : search.toDate();
        List<AttendVO> users = statMapper.selectStatUserList(search);
        List<LeaveSumVO> leaves = attendSvc.selectLeaveSum(null, search.toDate().getYear(), null);
        Map<String, String> hiredates = new HashMap<String, String>();
        leaves.forEach(leave -> hiredates.put(leave.getUserno(), leave.getHiredate()));

        // 주간 근무 시간을 온전히 계산하도록 기간의 앞뒤를 한 주 단위로 넓힌다
        LocalDate monday = from.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = to.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        Map<String, WorkSum> depts = new LinkedHashMap<String, WorkSum>();
        Map<String, WorkSum> months = new TreeMap<String, WorkSum>();
        Map<String, Integer> weeks = new HashMap<String, Integer>();
        WorkSum total = new WorkSum();
        if (!from.isAfter(to)) {
            months(search).stream().filter(month -> month.compareTo(to.toString()) <= 0).forEach(month -> months.put(month, new WorkSum()));
            for (AttendVO day : attendSvc.selectWorkPeriod(users, monday, sunday.isAfter(today) ? today : sunday)) {
                LocalDate date = LocalDate.parse(day.getAwdate());
                if (day.getMinutes() != null) {
                    weeks.merge(day.getUserno() + "/" + date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)), day.getMinutes(), Integer::sum);
                }
                String hiredate = hiredates.get(day.getUserno());
                if (date.isBefore(from) || date.isAfter(to) || (hiredate != null && hiredate.compareTo(day.getAwdate()) > 0)) {
                    continue;
                }
                depts.computeIfAbsent(day.getDeptnm(), key -> new WorkSum()).add(day);
                months.get(day.getAwdate().substring(0, 7)).add(day);
                total.add(day);
            }
        }

        Map<String, Object> ret = new HashMap<String, Object>();
        ret.put("sum", total.toMap("name", "합계"));
        List<Map<String, Object>> monthList = new ArrayList<Map<String, Object>>();
        months.forEach((month, sum) -> monthList.add(sum.toMap("ym", month)));
        ret.put("monthList", monthList);
        List<Map<String, Object>> deptList = new ArrayList<Map<String, Object>>();
        depts.forEach((dept, sum) -> deptList.add(sum.toMap("name", dept)));
        ret.put("deptList", deptList);
        List<Map<String, Object>> weekList = weekList(users, weeks);
        ret.put("weekList", weekList);
        ret.put("overcnt", weekList.stream().filter(row -> "Y".equals(row.get("over"))).count());
        ret.put("warncnt", weekList.stream().filter(row -> !"Y".equals(row.get("over"))).count());
        ret.put("year", search.toDate().getYear());
        fillLeave(ret, users, leaves);
        ret.put("chart", Map.of("labels", column(monthList, "ym"), "late", column(monthList, "late"), "noend", column(monthList, "noend"),
                "hours", column(monthList, "hours")));
        return ret;
    }

    /**
     * 한 주에 WARN_WEEK 이상 근무한 직원. 많이 일한 순서
     */
    private static List<Map<String, Object>> weekList(List<AttendVO> users, Map<String, Integer> weeks) {
        Map<String, AttendVO> userMap = users.stream().collect(Collectors.toMap(AttendVO::getUserno, user -> user));
        List<Map<String, Object>> ret = new ArrayList<Map<String, Object>>();
        weeks.entrySet().stream().filter(entry -> entry.getValue() >= WARN_WEEK)
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey())).forEach(entry -> {
                    String[] key = entry.getKey().split("/");
                    AttendVO user = userMap.get(key[0]);
                    Map<String, Object> row = new HashMap<String, Object>();
                    row.put("userno", key[0]);
                    row.put("usernm", user.getUsernm());
                    row.put("deptnm", user.getDeptnm());
                    row.put("from", key[1]);
                    row.put("to", LocalDate.parse(key[1]).plusDays(6).toString());
                    row.put("hours", hours(entry.getValue()));
                    row.put("over", entry.getValue() > AttendSvc.WEEK_LIMIT ? "Y" : "N");
                    ret.add(row);
                });
        return ret;
    }

    /**
     * 부서별 연차 사용률과 남은 연차가 많은 직원
     */
    private static void fillLeave(Map<String, Object> ret, List<AttendVO> users, List<LeaveSumVO> leaves) {
        Map<String, AttendVO> userMap = users.stream().collect(Collectors.toMap(AttendVO::getUserno, user -> user));
        Map<String, BigDecimal[]> depts = new LinkedHashMap<String, BigDecimal[]>();       // 부여, 사용
        BigDecimal[] sum = {BigDecimal.ZERO, BigDecimal.ZERO};
        List<Map<String, Object>> remains = new ArrayList<Map<String, Object>>();
        for (LeaveSumVO leave : leaves) {
            AttendVO user = userMap.get(leave.getUserno());
            if (user == null) {
                continue;
            }
            BigDecimal given = leave.getBasic().add(leave.getAdjust());
            for (BigDecimal[] target : List.of(sum, depts.computeIfAbsent(user.getDeptnm(), key -> new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO}))) {
                target[0] = target[0].add(given);
                target[1] = target[1].add(leave.getUsed());
            }
            if (leave.getRemain().signum() > 0) {
                remains.add(leaveRow("usernm", leave.getUsernm(), given, leave.getUsed(), Map.of("userno", leave.getUserno(), "deptnm", user.getDeptnm())));
            }
        }
        remains.sort(Comparator.comparing((Map<String, Object> row) -> (BigDecimal) row.get("remain")).reversed());
        List<Map<String, Object>> deptList = new ArrayList<Map<String, Object>>();
        depts.forEach((dept, value) -> deptList.add(leaveRow("name", dept, value[0], value[1], Map.of())));
        ret.put("leaveSum", leaveRow("name", "합계", sum[0], sum[1], Map.of()));
        ret.put("leaveDeptList", deptList);
        ret.put("leaveUserList", remains);
    }

    private static Map<String, Object> leaveRow(String key, String name, BigDecimal given, BigDecimal used, Map<String, Object> others) {
        Map<String, Object> ret = new HashMap<String, Object>(others);
        ret.put(key, name);
        ret.put("given", given);
        ret.put("used", used);
        ret.put("remain", given.subtract(used));
        ret.put("rate", given.signum() <= 0 ? null : used.multiply(BigDecimal.valueOf(100)).divide(given, 1, RoundingMode.HALF_UP));
        return ret;
    }

    /* =============================================================== 자원 예약 */

    /**
     * 가동률 = 근무일의 근무 시간(설정) 중에서 예약된 시간의 비율. 히트맵은 주말과 근무 시간 밖의 예약도 센다.
     */
    public Map<String, Object> selectReserve(StatSearchVO search) {
        Map<String, String> config = attendSvc.selectConfig();
        LocalTime start = LocalTime.parse(config.get("work.start"));
        LocalTime end = LocalTime.parse(config.get("work.end"));
        LocalDateTime first = search.fromDate().atStartOfDay();
        LocalDateTime last = search.toDate().plusDays(1).atStartOfDay();
        Set<LocalDate> workdays = dates(search).stream().filter(date -> scheduleSvc.getDayOff(date) == null).collect(Collectors.toSet());
        long available = workdays.size() * Duration.between(start, end).toMinutes();

        List<Map<String, Object>> resources = statMapper.selectStatResource(search);
        Map<Object, List<Map<String, Object>>> reserves = statMapper.selectStatReserve(search).stream().collect(Collectors.groupingBy(row -> row.get("rsno")));
        int[][] heat = new int[7][ReserveSvc.END_HOUR - ReserveSvc.START_HOUR];
        long totalUsed = 0;
        int totalCount = 0;
        int usable = 0;
        for (Map<String, Object> resource : resources) {
            List<Map<String, Object>> rows = reserves.getOrDefault(resource.get("rsno"), List.of());
            long minutes = 0;
            long used = 0;
            for (Map<String, Object> row : rows) {
                LocalDateTime from = max(first, LocalDateTime.parse(row.get("start").toString()));
                LocalDateTime to = min(last, LocalDateTime.parse(row.get("end").toString()));
                minutes += Duration.between(from, to).toMinutes();
                for (LocalDate date = from.toLocalDate(); date.atStartOfDay().isBefore(to); date = date.plusDays(1)) {
                    if (workdays.contains(date)) {
                        used += Math.max(0, Duration.between(max(from, date.atTime(start)), min(to, date.atTime(end))).toMinutes());
                    }
                    for (int hour = ReserveSvc.START_HOUR; hour < ReserveSvc.END_HOUR; hour++) {
                        if (from.isBefore(date.atTime(hour, 0).plusHours(1)) && to.isAfter(date.atTime(hour, 0))) {
                            heat[date.getDayOfWeek().getValue() - 1][hour - ReserveSvc.START_HOUR]++;
                        }
                    }
                }
            }
            resource.put("cnt", rows.size());
            resource.put("usercnt", rows.stream().map(row -> row.get("userno")).distinct().count());
            resource.put("hours", hours(minutes));
            resource.put("rate", rate(used, available));
            totalCount += rows.size();
            if ("Y".equals(resource.get("useflag"))) {
                usable++;
                totalUsed += used;
            }
        }
        resources.sort(Comparator.comparing((Map<String, Object> row) -> (BigDecimal) row.get("rate")).reversed());

        Map<String, Object> ret = new HashMap<String, Object>();
        ret.put("resourceList", resources);
        ret.put("cnt", totalCount);
        ret.put("usable", usable);
        ret.put("rate", rate(totalUsed, available * usable));
        ret.put("unused", resources.stream().filter(row -> "Y".equals(row.get("useflag")) && Integer.valueOf(0).equals(row.get("cnt"))).toList());
        ret.put("workdays", workdays.size());
        ret.put("worktime", start + " ~ " + end);
        fillHeat(ret, heat);
        return ret;
    }

    private static LocalDateTime max(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDateTime min(LocalDateTime a, LocalDateTime b) {
        return a.isBefore(b) ? a : b;
    }

    private static BigDecimal rate(long value, long total) {
        return total == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(value * 100).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
    }

    private static void fillHeat(Map<String, Object> ret, int[][] heat) {
        int max = Math.max(1, Arrays.stream(heat).flatMapToInt(Arrays::stream).max().orElse(1));
        List<Integer> hours = new ArrayList<Integer>();
        for (int hour = ReserveSvc.START_HOUR; hour < ReserveSvc.END_HOUR; hour++) {
            hours.add(hour);
        }
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < 7; i++) {
            List<Map<String, Object>> cells = new ArrayList<Map<String, Object>>();
            Map<String, Object> row = new HashMap<String, Object>();
            for (int j = 0; j < heat[i].length; j++) {
                cells.add(Map.of("cnt", heat[i][j], "hour", hours.get(j), "level", (heat[i][j] * 6 + max - 1) / max));       // 0~6
            }
            row.put("name", "월화수목금토일".substring(i, i + 1));
            row.put("cells", cells);
            rows.add(row);
        }
        ret.put("heatHours", hours);
        ret.put("heatList", rows);
    }

    /* =============================================================== 보안 */

    public Map<String, Object> selectSecurity(StatSearchVO search) {
        Map<String, Object> ret = new HashMap<String, Object>();
        List<LocalDate> dates = dates(search);
        List<Map<String, Object>> days = statMapper.selectStatAuditDay(search);
        List<Object> logins = fillDays(dates, days, "logincnt");
        List<Object> fails = fillDays(dates, days, "failcnt");
        ret.put("logincnt", sum(logins));
        ret.put("failcnt", sum(fails));
        ret.put("downcnt", sum(fillDays(dates, days, "downcnt")));
        ret.put("ipList", statMapper.selectStatFailIp(search));
        ret.put("userList", statMapper.selectStatFailUser(search));
        ret.put("downloadList", statMapper.selectStatDownload(search));
        ret.put("otp", statMapper.selectStatOtp(search));
        ret.put("noOtpList", statMapper.selectStatNoOtp(search));
        ret.put("idleList", statMapper.selectStatIdle(search));
        ret.put("chart", Map.of("labels", dates.stream().map(LocalDate::toString).toList(), "login", logins, "fail", fails));
        return ret;
    }

    private static long sum(List<Object> values) {
        return values.stream().mapToLong(value -> ((Number) value).longValue()).sum();
    }
}
