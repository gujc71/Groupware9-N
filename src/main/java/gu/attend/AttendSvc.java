package gu.attend;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import gu.common.Field3VO;
import gu.common.TtlCache;
import gu.schedule.ScheduleSvc;

/**
 * 근태와 연차.
 */
@Service
public class AttendSvc {
    public static final int WEEK_LIMIT = 52 * 60;       // 주 최대 근무 시간(분)
    static final int MAX_LEAVE = 25;                    // 연차 한도

    private final AttendMapper attendMapper;
    private final ScheduleSvc scheduleSvc;

    public AttendSvc(AttendMapper attendMapper, ScheduleSvc scheduleSvc) {
        this.attendMapper = attendMapper;
        this.scheduleSvc = scheduleSvc;
    }

    private final TtlCache<String, Map<String, String>> configCache = new TtlCache<String, Map<String, String>>(60);

    /* =============================================================== 설정 */

    /**
     * 근무 시간 설정: work.start, work.end(HH:mm), work.break(분)
     */
    public Map<String, String> selectConfig() {
        return configCache.get("all", () -> {
            Map<String, String> ret = new HashMap<String, String>(Map.of("work.start", "09:00", "work.end", "18:00", "work.break", "60"));
            List<Field3VO> list = attendMapper.selectConfigList();
            list.forEach(row -> ret.put(row.getField1(), row.getField2()));
            return ret;
        });
    }

    public void saveConfig(Map<String, String> config) {
        config.forEach((key, value) -> attendMapper.saveConfig(new Field3VO(key, value, null)));
        configCache.clear();
    }

    public void clearConfigCache() {
        configCache.clear();
    }

    /* =============================================================== 출퇴근 */

    /**
     * 출근. 이미 출근했으면 false
     */
    public boolean insertWorkStart(String userno, String ip) {
        AttendVO param = new AttendVO();
        param.setUserno(userno);
        param.setStartip(ip);
        return attendMapper.insertWorkStart(param) > 0;
    }

    /**
     * 퇴근. 다시 누르면 마지막 시각으로 바뀐다. 출근 기록이 없으면 false
     */
    public boolean updateWorkEnd(String userno, String ip) {
        AttendVO param = new AttendVO();
        param.setUserno(userno);
        param.setEndip(ip);
        return attendMapper.updateWorkEnd(param) > 0;
    }

    public void saveWork(AttendVO param) {
        attendMapper.saveWork(param);
    }

    /**
     * 근태를 볼 수 있는 사용자. all: 전체(관리자), 아니면 부서장으로 있는 부서와 하위 부서의 사용자
     */
    public List<AttendVO> selectTeamUsers(String userno, boolean all, String deptno) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("userno", userno);
        param.put("all", all);
        param.put("deptno", deptno);
        return attendMapper.selectTeamUsers(param);
    }

    /**
     * 한 사용자의 기간별 근태. 하루에 한 줄
     */
    public List<AttendVO> selectWorkDays(String userno, LocalDate from, LocalDate to) {
        // 주간 누계를 위해 월요일부터 계산한다
        LocalDate monday = from.minusDays(from.getDayOfWeek().getValue() - 1L);
        Map<String, AttendVO> works = selectWorks(userno, monday, to);
        List<LeaveVO> leaves = selectLeaves(userno, monday, to);
        List<AttendVO> list = new ArrayList<AttendVO>();
        int week = 0;
        for (LocalDate date = monday; !date.isAfter(to); date = date.plusDays(1)) {
            AttendVO day = works.getOrDefault(userno + "/" + date, new AttendVO());
            fill(day, userno, date, leaves, scheduleSvc.getDayOff(date));
            week = (date.getDayOfWeek().getValue() == 1 ? 0 : week) + (day.getMinutes() == null ? 0 : day.getMinutes());
            day.setWeekminutes(week);
            if (!date.isBefore(from)) {
                list.add(day);
            }
        }
        return list;
    }

    /**
     * 여러 사용자의 하루 근태.
     */
    public List<AttendVO> selectWorkUsers(List<AttendVO> users, LocalDate date) {
        Map<String, AttendVO> works = selectWorks(null, date, date);
        List<LeaveVO> leaves = selectLeaves(null, date, date);
        String holiday = scheduleSvc.getDayOff(date);
        List<AttendVO> list = new ArrayList<AttendVO>();
        for (AttendVO user : users) {
            AttendVO day = works.getOrDefault(user.getUserno() + "/" + date, new AttendVO());
            fill(day, user.getUserno(), date, leaves, holiday);
            day.setUsernm(user.getUsernm());
            day.setDeptnm(user.getDeptnm());
            list.add(day);
        }
        return list;
    }

    /**
     * 여러 사용자의 기간별 근태(통계용). 사용자마다 하루에 한 줄. 주간 누계는 계산하지 않는다.
     */
    public List<AttendVO> selectWorkPeriod(List<AttendVO> users, LocalDate from, LocalDate to) {
        Map<String, AttendVO> works = selectWorks(null, from, to);
        Map<String, List<LeaveVO>> leaves = selectLeaves(null, from, to).stream().collect(Collectors.groupingBy(LeaveVO::getUserno));
        List<AttendVO> list = new ArrayList<AttendVO>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            String holiday = scheduleSvc.getDayOff(date);
            for (AttendVO user : users) {
                AttendVO day = works.getOrDefault(user.getUserno() + "/" + date, new AttendVO());
                fill(day, user.getUserno(), date, leaves.getOrDefault(user.getUserno(), List.of()), holiday);
                day.setUsernm(user.getUsernm());
                day.setDeptnm(user.getDeptnm());
                list.add(day);
            }
        }
        return list;
    }

    private static Map<String, Object> period(String userno, LocalDate from, LocalDate to) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("userno", userno);
        param.put("from", from.toString());
        param.put("to", to.toString());
        return param;
    }

    private Map<String, AttendVO> selectWorks(String userno, LocalDate from, LocalDate to) {
        List<AttendVO> list = attendMapper.selectWorkList(period(userno, from, to));
        Map<String, AttendVO> ret = new HashMap<String, AttendVO>();
        list.forEach(work -> ret.put(work.getUserno() + "/" + work.getAwdate(), work));
        return ret;
    }

    private List<LeaveVO> selectLeaves(String userno, LocalDate from, LocalDate to) {
        return attendMapper.selectLeavePeriod(period(userno, from, to));
    }

    private void fill(AttendVO day, String userno, LocalDate date, List<LeaveVO> leaves, String holiday) {
        Map<String, String> config = selectConfig();
        String str = date.toString();
        day.setUserno(userno);
        day.setAwdate(str);
        day.setDayofweek(date.getDayOfWeek().getValue() % 7 + 1);
        day.setHoliday(holiday);
        for (LeaveVO leave : leaves) {
            if (userno.equals(leave.getUserno()) && str.compareTo(leave.getStartdate()) >= 0 && str.compareTo(leave.getEnddate()) <= 0) {
                day.setLeave(leave.getAlreason() == null ? "휴가" : leave.getAlreason());
            }
        }
        day.setMinutes(workMinutes(day.getMinutes(), Integer.parseInt(config.get("work.break"))));

        boolean today = date.equals(LocalDate.now());
        boolean started = day.getStarttime() != null;
        day.setWorking(started && day.getEndtime() == null && today);
        if (day.getHoliday() != null || (day.getLeave() != null && !day.getLeave().contains("반차"))) {
            return;     // 쉬는 날에는 지각, 조퇴를 표시하지 않는다
        }
        day.setLate(started && day.getStarttime().compareTo(config.get("work.start")) > 0 && !(day.getLeave() != null && day.getLeave().contains("오전")));
        // 자정을 넘긴 퇴근은 'MM-dd HH:mm'이다
        day.setEarly(day.getEndtime() != null && day.getEndtime().length() == 5 && day.getEndtime().compareTo(config.get("work.end")) < 0
                && !(day.getLeave() != null && day.getLeave().contains("오후")));
        day.setAbsent(!started && day.getLeave() == null && (date.isBefore(LocalDate.now())
                || (today && LocalTime.now().toString().compareTo(config.get("work.start")) > 0)));
    }

    /**
     * 근무 시간(분). 4시간을 넘게 있으면 휴게시간을 뺀다.
     */
    static Integer workMinutes(Integer minutes, int rest) {
        return minutes == null ? null : minutes <= 240 ? minutes : Integer.valueOf(Math.max(240, minutes - rest));
    }

    /* =============================================================== 연차 */

    /**
     * 연도의 기본 연차(회계연도 기준). 입사한 해에는 한 달 일할 때마다 1일(최대 11일), 다음 해에는 일한 날에 비례한 15일,
     * 그 다음부터는 15일에 2년마다 1일을 더한다(최대 25일).
     */
    static BigDecimal basicLeave(LocalDate hire, int year, LocalDate today) {
        if (hire == null || hire.getYear() > year) {
            return BigDecimal.ZERO;
        }
        int monthly = 0;        // 이 해에 생긴 월 단위 연차
        for (int i = 1; i <= 11; i++) {
            LocalDate date = hire.plusMonths(i);
            if (date.getYear() == year && !date.isAfter(today)) {
                monthly++;
            }
        }
        boolean full = hire.getDayOfYear() == 1;        // 1월 1일 입사자는 첫해부터 1년을 채운다
        int years = year - hire.getYear() - (full ? 0 : 1);     // 12월 31일까지 채운 근속연수
        if (years >= 1) {
            return BigDecimal.valueOf(Math.min(MAX_LEAVE, 15 + (years - 1) / 2) + (long) monthly);
        }
        BigDecimal ratio = BigDecimal.ZERO;
        if (year == hire.getYear() + 1) {
            LocalDate end = LocalDate.of(hire.getYear(), 12, 31);
            long days = ChronoUnit.DAYS.between(hire, end) + 1;
            ratio = BigDecimal.valueOf(15 * days * 2).divide(BigDecimal.valueOf(end.getDayOfYear()), 0, RoundingMode.CEILING)     // 0.5일 단위로 올림
                    .divide(BigDecimal.valueOf(2));
        }
        return ratio.add(BigDecimal.valueOf(monthly));
    }

    public List<LeaveSumVO> selectLeaveSum(String userno, int year, String keyword) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("userno", userno);
        param.put("year", year);
        param.put("keyword", keyword);
        List<LeaveSumVO> list = attendMapper.selectLeaveSum(param);
        for (LeaveSumVO sum : list) {
            sum.setBasic(basicLeave(sum.getHiredate() == null ? null : LocalDate.parse(sum.getHiredate()), year, LocalDate.now()));
            sum.setRemain(sum.getBasic().add(sum.getAdjust()).subtract(sum.getUsed()));
        }
        return list;
    }

    public List<LeaveVO> selectLeaveList(String userno, int year) {
        Map<String, Object> param = new HashMap<String, Object>();
        param.put("userno", userno);
        param.put("year", year);
        return attendMapper.selectLeaveList(param);
    }

    public void insertLeave(LeaveVO param) {
        attendMapper.insertLeave(param);
    }

    public void deleteLeaveAdjust(String alno) {
        attendMapper.deleteLeaveAdjust(alno);
    }

    /**
     * 승인된 휴가를 기록한다. 주말과 공휴일은 빼고, 연도가 바뀌면 나누어 차감한다.
     * type: 휴가 종류. 없거나 '연차'면 하루에 1일, '반차'면 0.5일, 그 밖(병가, 경조 등)은 차감하지 않는다.
     */
    public void insertUse(String userno, String docno, LocalDate start, LocalDate end, String type) {
        BigDecimal unit = type == null || type.contains("연차") ? BigDecimal.ONE : type.contains("반차") ? new BigDecimal("0.5") : BigDecimal.ZERO;
        for (LocalDate from = start; !from.isAfter(end); from = LocalDate.of(from.getYear() + 1, 1, 1)) {
            LocalDate last = LocalDate.of(from.getYear(), 12, 31);
            LocalDate to = last.isBefore(end) ? last : end;
            long days = from.datesUntil(to.plusDays(1)).filter(date -> scheduleSvc.getDayOff(date) == null).count();
            LeaveVO param = new LeaveVO();
            param.setUserno(userno);
            param.setAlyear(from.getYear());
            param.setAltype("U");
            param.setAldays(unit.multiply(BigDecimal.valueOf(-days)).toPlainString());
            param.setStartdate(from.toString());
            param.setEnddate(to.toString());
            param.setDocno(docno);
            param.setAlreason(type == null ? "연차" : type);
            attendMapper.insertLeave(param);
        }
    }

    /**
     * 휴가 문서가 삭제되면 차감한 연차를 되돌린다.
     */
    public void deleteUse(String docno) {
        attendMapper.deleteLeaveByDoc(docno);
    }
}
