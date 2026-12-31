package gu.attend;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Year;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import gu.admin.organ.DeptSvc;
import gu.common.UserError;
import gu.etc.AlertSvc;
import gu.etc.AuditSvc;

/**
 * 근태, 휴가. /admin으로 시작하는 것은 관리자(근태 권한)만.
 */
@Controller
public class AttendCtr {

    private final AttendSvc attendSvc;
    private final DeptSvc deptSvc;
    private final AlertSvc alertSvc;
    private final AuditSvc auditSvc;

    public AttendCtr(AttendSvc attendSvc, DeptSvc deptSvc, AlertSvc alertSvc, AuditSvc auditSvc) {
        this.attendSvc = attendSvc;
        this.deptSvc = deptSvc;
        this.alertSvc = alertSvc;
        this.auditSvc = auditSvc;
    }

    private static String userno(HttpServletRequest request) {
        return request.getSession().getAttribute("userno").toString();
    }

    /**
     * 모든 사용자의 근태를 볼 수 있는 사람: 관리자, 근태 관리 권한.
     */
    private static boolean isAdmin(HttpServletRequest request) {
        Object perm = request.getSession().getAttribute("adminperm");
        return "A".equals(request.getSession().getAttribute("userrole")) || (perm != null && perm.toString().contains("T"));
    }

    /**
     * 부서장 또는 관리자가 볼 수 있는 사용자면 그 정보, 아니면 null
     */
    private AttendVO findTeamUser(HttpServletRequest request, String target) {
        return attendSvc.selectTeamUsers(userno(request), isAdmin(request), null).stream()
                .filter(user -> user.getUserno().equals(target)).findFirst().orElse(null);
    }

    private static LocalDate toDate(String str) {
        try {
            return str == null || str.isBlank() ? LocalDate.now() : LocalDate.parse(str);
        } catch (DateTimeException ex) {
            return LocalDate.now();
        }
    }

    private static int toYear(Integer year) {
        return year == null || year < 2000 || year > 2100 ? Year.now().getValue() : year;
    }

    /* =============================================================== 출퇴근 */

    /**
     * 출근(type=start), 퇴근(type=end). Ajax
     */
    @PostMapping("/attendSave")
    @ResponseBody
    public Map<String, ?> attendSave(HttpServletRequest request, String type) {
        String userno = userno(request);
        if ("start".equals(type)) {
            if (!attendSvc.insertWorkStart(userno, request.getRemoteAddr())) {
                throw new UserError("이미 출근 처리되었습니다.");
            }
        } else if (!attendSvc.updateWorkEnd(userno, request.getRemoteAddr())) {
            throw new UserError("출근 기록이 없습니다. 부서장에게 정정을 요청해 주세요.");
        }
        return Map.of("result", "OK");
    }

    /**
     * 월별 근태. userno가 있으면 부서원의 근태
     */
    @GetMapping("/attendList")
    public String attendList(HttpServletRequest request, String userno, String month, ModelMap modelMap) {
        String target = userno == null || userno.isEmpty() ? userno(request) : userno;
        if (!target.equals(userno(request))) {
            AttendVO user = findTeamUser(request, target);
            if (user == null) {
                return "common/noAuth";
            }
            modelMap.addAttribute("user", user);
        }
        YearMonth ym;
        try {
            ym = month == null || month.isEmpty() ? YearMonth.now() : YearMonth.parse(month);
        } catch (DateTimeException ex) {
            ym = YearMonth.now();
        }
        List<AttendVO> list = attendSvc.selectWorkDays(target, ym.atDay(1), ym.atEndOfMonth());
        modelMap.addAttribute("listview", list);
        modelMap.addAttribute("ym", ym);
        modelMap.addAttribute("prevMonth", ym.minusMonths(1));
        modelMap.addAttribute("nextMonth", ym.plusMonths(1));
        modelMap.addAttribute("today", LocalDate.now().toString());
        modelMap.addAttribute("workdays", list.stream().filter(day -> day.getStarttime() != null).count());
        modelMap.addAttribute("total", list.stream().mapToInt(day -> day.getMinutes() == null ? 0 : day.getMinutes()).sum());
        modelMap.addAttribute("late", list.stream().filter(AttendVO::getLate).count());
        modelMap.addAttribute("early", list.stream().filter(AttendVO::getEarly).count());
        modelMap.addAttribute("absent", list.stream().filter(AttendVO::getAbsent).count());
        modelMap.addAttribute("config", attendSvc.selectConfig());
        modelMap.addAttribute("weekLimit", AttendSvc.WEEK_LIMIT);
        return "attend/AttendList";
    }

    /**
     * 부서 근무현황. 부서장과 관리자
     */
    @GetMapping("/attendTeamList")
    public String attendTeamList(HttpServletRequest request, String date, String deptno, ModelMap modelMap) {
        boolean admin = isAdmin(request);
        LocalDate day = toDate(date);
        List<AttendVO> list = attendSvc.selectWorkUsers(attendSvc.selectTeamUsers(userno(request), admin, admin ? deptno : null), day);
        modelMap.addAttribute("listview", list);
        modelMap.addAttribute("date", day.toString());
        modelMap.addAttribute("prevDate", day.minusDays(1));
        modelMap.addAttribute("nextDate", day.plusDays(1));
        modelMap.addAttribute("holiday", list.isEmpty() ? null : list.get(0).getHoliday());
        modelMap.addAttribute("isAdmin", admin);
        modelMap.addAttribute("deptno", deptno);
        modelMap.addAttribute("deptList", admin ? deptSvc.selectUsedDeptList() : List.of());
        modelMap.addAttribute("working", list.stream().filter(AttendVO::getWorking).count());
        modelMap.addAttribute("leave", list.stream().filter(row -> row.getLeave() != null).count());
        modelMap.addAttribute("late", list.stream().filter(AttendVO::getLate).count());
        modelMap.addAttribute("absent", list.stream().filter(AttendVO::getAbsent).count());
        return "attend/AttendTeamList";
    }

    /**
     * 출퇴근 정정. 부서장(본인 제외)과 관리자. Ajax
     */
    @PostMapping("/attendEditSave")
    @ResponseBody
    public Map<String, ?> attendEditSave(HttpServletRequest request, AttendVO param) {
        AttendVO user = findTeamUser(request, param.getUserno());
        if (user == null || (user.getUserno().equals(userno(request)) && !isAdmin(request))) {
            throw new UserError("본인이 관리하는 부서원의 기록만 정정할 수 있습니다.");
        }
        if (param.getAwmemo() == null || param.getAwmemo().isBlank()) {
            throw new UserError("정정 사유를 입력해 주세요.");
        }
        LocalDateTime start;
        LocalDateTime end;
        try {
            LocalDate date = LocalDate.parse(param.getAwdate());
            if (date.isAfter(LocalDate.now())) {
                throw new UserError("지난 날짜의 기록만 정정할 수 있습니다.");
            }
            start = date.atTime(LocalTime.parse(param.getStarttime()));
            end = param.getEndtime() == null || param.getEndtime().isEmpty() ? null : date.atTime(LocalTime.parse(param.getEndtime()));
        } catch (DateTimeException | NullPointerException ex) {
            throw new UserError("출근 시각과 퇴근 시각을 확인해 주세요.");
        }
        if (end != null && end.isBefore(start)) {
            end = end.plusDays(1);      // 자정을 넘긴 퇴근
        }
        param.setStarttime(start.toString().replace('T', ' '));
        param.setEndtime(end == null ? null : end.toString().replace('T', ' '));
        param.setEditnm(userno(request));       // EDITNO
        attendSvc.saveWork(param);
        auditSvc.insertAudit(request, "관리", "근태 정정 " + user.getUsernm() + " " + param.getStarttime() + " ~ " + (end == null ? "" : param.getEndtime()) + " / " + param.getAwmemo());
        alertSvc.insertAlert(List.of(user.getUserno()), "근태", param.getAwdate() + " 출퇴근 기록이 정정되었습니다.",
                "attendList?month=" + param.getAwdate().substring(0, 7), userno(request));
        return Map.of("result", "OK");
    }

    /* =============================================================== 연차 */

    /**
     * 연차 현황. userno가 있으면 부서원의 연차
     */
    @GetMapping("/leaveList")
    public String leaveList(HttpServletRequest request, String userno, Integer year, ModelMap modelMap) {
        String target = userno == null || userno.isEmpty() ? userno(request) : userno;
        if (!target.equals(userno(request)) && findTeamUser(request, target) == null) {
            return "common/noAuth";
        }
        int yy = toYear(year);
        modelMap.addAttribute("year", yy);
        modelMap.addAttribute("sum", attendSvc.selectLeaveSum(target, yy, null).get(0));
        modelMap.addAttribute("listview", attendSvc.selectLeaveList(target, yy));
        modelMap.addAttribute("mine", target.equals(userno(request)));
        modelMap.addAttribute("isAdmin", isAdmin(request));
        return "attend/LeaveList";
    }

    /**
     * 연차 관리: 모든 사용자의 연차와 근무 시간 설정
     */
    @GetMapping("/adminLeaveList")
    public String adminLeaveList(Integer year, String keyword, ModelMap modelMap) {
        int yy = toYear(year);
        modelMap.addAttribute("year", yy);
        modelMap.addAttribute("keyword", keyword);
        modelMap.addAttribute("listview", attendSvc.selectLeaveSum(null, yy, keyword));
        modelMap.addAttribute("config", attendSvc.selectConfig());
        return "attend/AdminLeaveList";
    }

    /**
     * 연차 조정. 여러 사용자를 한 번에 조정할 수 있다. Ajax
     */
    @PostMapping("/adminLeaveSave")
    @ResponseBody
    public Map<String, ?> adminLeaveSave(HttpServletRequest request, String[] checkRow, Integer year, String aldays, String alreason) {
        if (checkRow == null || checkRow.length == 0) {
            throw new UserError("사용자를 선택해 주세요.");
        }
        if (aldays == null || !aldays.trim().matches("[+-]?\\d{1,3}(\\.[05])?") || new BigDecimal(aldays.trim()).signum() == 0) {
            throw new UserError("일수는 0.5일 단위의 숫자로 입력해 주세요. 줄일 때는 -를 붙입니다.");
        }
        if (alreason == null || alreason.isBlank()) {
            throw new UserError("사유를 입력해 주세요.");
        }
        for (String userno : checkRow) {
            LeaveVO param = new LeaveVO();
            param.setUserno(userno);
            param.setAlyear(toYear(year));
            param.setAltype("G");
            param.setAldays(new BigDecimal(aldays.trim()).toPlainString());
            param.setAlreason(alreason);
            param.setAdminnm(userno(request));      // ADMINNO
            attendSvc.insertLeave(param);
        }
        alertSvc.insertAlert(List.of(checkRow), "근태", "연차가 " + new BigDecimal(aldays.trim()).toPlainString() + "일 조정되었습니다: " + alreason,
                "leaveList?year=" + toYear(year), userno(request));
        return Map.of("result", "OK");
    }

    @PostMapping("/adminLeaveDelete")
    @ResponseBody
    public Map<String, ?> adminLeaveDelete(String alno) {
        attendSvc.deleteLeaveAdjust(alno);
        return Map.of("result", "OK");
    }

    /**
     * 근무 시간 설정. Ajax
     */
    @PostMapping("/adminAttendConfigSave")
    @ResponseBody
    public Map<String, ?> adminAttendConfigSave(String start, String end, String rest) {
        String time = "([01]\\d|2[0-3]):[0-5]\\d";
        if (start == null || end == null || rest == null || !start.matches(time) || !end.matches(time) || start.compareTo(end) >= 0
                || !rest.matches("\\d{1,3}")) {
            throw new UserError("출근 시각, 퇴근 시각과 휴게시간을 확인해 주세요.");
        }
        attendSvc.saveConfig(Map.of("work.start", start, "work.end", end, "work.break", rest));
        return Map.of("result", "OK");
    }
}
