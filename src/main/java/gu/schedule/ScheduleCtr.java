package gu.schedule;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import gu.common.UserError;
import gu.etc.EtcSvc;
import gu.member.UserConfig;
import gu.reserve.ReserveSvc;
import gu.reserve.ResourceVO;

@Controller 
public class ScheduleCtr {

    private final ScheduleSvc scheduleSvc;
    
    private final EtcSvc etcSvc; 

    private final ReserveSvc reserveSvc;

    private final IcalSvc icalSvc;

    public ScheduleCtr(ScheduleSvc scheduleSvc, EtcSvc etcSvc, ReserveSvc reserveSvc, IcalSvc icalSvc) {
        this.scheduleSvc = scheduleSvc;
        this.etcSvc = etcSvc;
        this.reserveSvc = reserveSvc;
        this.icalSvc = icalSvc;
    }
    
    static final Logger LOGGER = LoggerFactory.getLogger(ScheduleCtr.class);
    
    /**
     * 리스트.
     */
    @GetMapping("/scheduleList")
    public String scheduleList(HttpServletRequest request, MonthVO searchVO, String view, String date, ModelMap modelMap) {
        String userno = request.getSession().getAttribute("userno").toString();
        // 메뉴에서 바로 열었으면 개인 설정의 보기와 범위. 전체 범위를 고르면 scope가 빈 문자열로 전달된다
        UserConfig my = UserConfig.current();
        if (empty(view) && empty(date) && empty(searchVO.getYear())) {
            view = my.getView();
        }
        if (searchVO.getScope() == null) {
            searchVO.setScope(my.getScope());
        }
        if ("week".equals(view) || "day".equals(view)) {
            return scheduleTime(userno, searchVO, view, date, modelMap);
        }
        
        // 
        if (searchVO.getYear()==null || "".equals(searchVO.getYear())) {
            searchVO.setYear(String.valueOf(LocalDate.now().getYear()));
            searchVO.setMonth(String.valueOf(LocalDate.now().getMonthValue()));
        }
        // 0월, 13월은 이전/다음 연도로 넘긴다.
        YearMonth ym = YearMonth.of(toInt(searchVO.getYear()), 1).plusMonths(toInt(searchVO.getMonth()) - 1L);
        searchVO.setYear(String.valueOf(ym.getYear()));
        searchVO.setMonth(String.valueOf(ym.getMonthValue()));
        if (searchVO.getScope() == null || !searchVO.getScope().matches("[YDN]")) {
        	searchVO.setScope("");
        }
        
        List<?> listview  = scheduleSvc.selectCalendar(searchVO, userno);
        
        modelMap.addAttribute("listview", listview);
        modelMap.addAttribute("searchVO", searchVO);
        modelMap.addAttribute("dayofweek", ym.atDay(1).getDayOfWeek().getValue() % 7);
        modelMap.addAttribute("today", LocalDate.now().toString());
        modelMap.addAttribute("sstypeList", etcSvc.selectClassCode("4"));
        
        return "schedule/ScheduleList";
    }
    
    /**
     * 주간, 일간. 시간표로 표시한다.
     */
    private String scheduleTime(String userno, MonthVO searchVO, String view, String date, ModelMap modelMap) {
        LocalDate day;
        try {
            day = empty(date) ? LocalDate.now() : LocalDate.parse(date);
        } catch (DateTimeException ex) {
            day = LocalDate.now();
        }
        boolean week = "week".equals(view);
        LocalDate from = week ? day.minusDays(day.getDayOfWeek().getValue() % 7) : day;
        LocalDate to = week ? from.plusDays(6) : day;
        if (searchVO.getScope() == null || !searchVO.getScope().matches("[YDN]")) {
            searchVO.setScope("");
        }
        Map<String, List<ScheduleDetailVO>> schedules = scheduleSvc.selectScheduleByDate(userno, from.toString(), to.toString(), searchVO.getScope());
        List<CalendarVO> list = new ArrayList<CalendarVO>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            List<ScheduleDetailVO> items = schedules.get(d.toString());
            ScheduleSvc.setLanes(items);
            list.add(new CalendarVO(d, items));
        }
        searchVO.setYear(String.valueOf(day.getYear()));
        searchVO.setMonth(String.valueOf(day.getMonthValue()));
        modelMap.addAttribute("listview", list);
        modelMap.addAttribute("searchVO", searchVO);
        modelMap.addAttribute("view", view);
        modelMap.addAttribute("date", day.toString());
        modelMap.addAttribute("from", from);
        modelMap.addAttribute("to", to);
        modelMap.addAttribute("prevDate", day.minusDays(week ? 7 : 1));
        modelMap.addAttribute("nextDate", day.plusDays(week ? 7 : 1));
        modelMap.addAttribute("today", LocalDate.now().toString());
        modelMap.addAttribute("sstypeList", etcSvc.selectClassCode("4"));
        return "schedule/ScheduleTime";
    }

    /**
     * 연월 파라미터 변환. 숫자가 아니면 1.
     */
    private int toInt(String val) {
        return val != null && val.matches("\\d{1,4}") ? Integer.parseInt(val) : 1;
    }

    /**
     * 수정/삭제 권한: 작성자와 관리자.
     */
    private boolean canEdit(HttpServletRequest request, ScheduleVO scheduleInfo) {
        return scheduleInfo != null && (request.getSession().getAttribute("userno").toString().equals(scheduleInfo.getUserno())
                || "A".equals(request.getSession().getAttribute("userrole")));
    }

    private static String userno(HttpServletRequest request) {
        return request.getSession().getAttribute("userno").toString();
    }

    private static boolean empty(String str) {
        return str == null || "".equals(str);
    }

    /** 
     * 쓰기. one=Y면 반복 일정에서 cddate의 회차만 떼어서 수정한다.
     */
    @GetMapping("/scheduleForm")
    public String scheduleForm(HttpServletRequest request, ScheduleVO scheduleInfo, String cddate, String hour, String one, ModelMap modelMap) {
        if (!empty(scheduleInfo.getSsno())) {
            String ssno = scheduleInfo.getSsno();
            scheduleInfo = scheduleSvc.selectScheduleOne(scheduleInfo);
            if (!canEdit(request, scheduleInfo)) {
                return "common/noAuth";
            }
            List<AttendeeVO> attendees = scheduleSvc.selectAttendeeList(ssno);
            scheduleInfo.setAttendees(attendees.stream().map(AttendeeVO::getUserno).collect(Collectors.joining(",")));
            scheduleInfo.setAttendeenms(attendees.stream().map(AttendeeVO::getUsernm).collect(Collectors.joining(",")));
            scheduleInfo.setRsnos(reserveSvc.selectScheduleResource(ssno).stream().map(ResourceVO::getRsno).collect(Collectors.joining(",")));
            if ("Y".equals(one) && !empty(cddate) && !"1".equals(scheduleInfo.getSsrepeattype())) {
                scheduleInfo.setExceptno(ssno);
                scheduleInfo.setExceptdate(cddate);
                scheduleInfo.setSsno(null);
                scheduleInfo.setSsstartdate(cddate);
                scheduleInfo.setSsenddate(cddate);
                scheduleInfo.setSsrepeattype("1");
                scheduleInfo.setSsrepeatoption(null);
                scheduleInfo.setSsrepeatend(null);
            }
        } else {
            scheduleInfo.setSstype("1");
            scheduleInfo.setSsisopen("Y");
            scheduleInfo.setSsalarm(UserConfig.current().getAlarm());
            scheduleInfo.setSsallday("N");
            scheduleInfo.setSsrepeattype("1");
            if (empty(cddate)) {
                cddate = LocalDate.now().toString();
            }
            // 주간, 일간 화면에서 시간을 눌렀으면 그 시간부터 1시간
            boolean time = hour != null && hour.matches("[01]?\\d|2[0-3]");
            scheduleInfo.setSsstartdate(cddate);
            scheduleInfo.setSsstarthour(time ? String.format("%02d", Integer.parseInt(hour)) : "09");
            scheduleInfo.setSsstartminute("00");
            scheduleInfo.setSsenddate(cddate);
            scheduleInfo.setSsendhour(time ? String.format("%02d", Integer.parseInt(hour) + 1) : "18");
            scheduleInfo.setSsendminute("00");
        }
        modelMap.addAttribute("scheduleInfo", scheduleInfo);
        modelMap.addAttribute("sstypeList", etcSvc.selectClassCode("4"));
        modelMap.addAttribute("resourceList", reserveSvc.selectResourceList(true));
        
        return "schedule/ScheduleForm";
    }
    
    /**
     * 저장.
     */
    @PostMapping("/scheduleSave")
    public String scheduleSave(HttpServletRequest request, @Valid ScheduleVO scheduleInfo, ModelMap modelMap) {
        String userno = userno(request);
        scheduleInfo.setUserno(userno);
        for (String ssno : new String[] {scheduleInfo.getSsno(), scheduleInfo.getExceptno()}) {
            if (!empty(ssno)) {
                ScheduleVO param = new ScheduleVO();
                param.setSsno(ssno);
                ScheduleVO old = scheduleSvc.selectScheduleOne(param);
                if (!canEdit(request, old)) {
                    return "common/noAuth";
                }
                scheduleInfo.setUserno(old.getUserno());        // 관리자가 회차를 떼어서 수정해도 작성자는 그대로
            }
        }
        if (scheduleInfo.getSsisopen() == null || !scheduleInfo.getSsisopen().matches("[YDN]")) {
            scheduleInfo.setSsisopen("N");
        }
        if (scheduleInfo.getSsalarm() != null && (scheduleInfo.getSsalarm() < 0 || scheduleInfo.getSsalarm() > 10080)) {
            scheduleInfo.setSsalarm(null);
        }
        if (scheduleInfo.getAttendees() == null) {
            scheduleInfo.setAttendees("");
        }
        if (scheduleInfo.getRsnos() == null) {
            scheduleInfo.setRsnos("");
        }
        if ("Y".equals(scheduleInfo.getSsallday())) {	// 종일 일정은 목록에서 먼저 보이도록 00시로 저장
            scheduleInfo.setSsstarthour("00");
            scheduleInfo.setSsstartminute("00");
            scheduleInfo.setSsendhour("24");
            scheduleInfo.setSsendminute("00");
        } else {
            scheduleInfo.setSsallday("N");
        }
        String start = scheduleInfo.getSsstartdate() + scheduleInfo.getSsstarthour() + scheduleInfo.getSsstartminute();
        String end = scheduleInfo.getSsenddate() + scheduleInfo.getSsendhour() + scheduleInfo.getSsendminute();
        if ("1".equals(scheduleInfo.getSsrepeattype()) && start.compareTo(end) > 0) {
            throw new UserError("종료일시가 시작일시보다 빠릅니다.");
        }
        scheduleSvc.insertSchedule(scheduleInfo, userno);

        modelMap.addAttribute("url", "scheduleList?year=" + scheduleInfo.getSsstartdate().substring(0, 4) + "&month=" + Integer.parseInt(scheduleInfo.getSsstartdate().substring(5, 7)));
        return "common/formClose";
    }

    /**
     * 참석자와 자원의 빈 시간. Ajax. 일정의 내용은 보내지 않는다.
     */
    @GetMapping("/scheduleBusy")
    @ResponseBody
    public List<Map<String, Object>> scheduleBusy(HttpServletRequest request, String users, String rsnos, String date, String ssno) {
        LocalDate day;
        try {
            day = LocalDate.parse(date);
        } catch (DateTimeException | NullPointerException ex) {
            throw new UserError("날짜를 확인해 주세요.");
        }
        List<String> list = new ArrayList<String>();
        list.add(userno(request));
        list.addAll(ScheduleSvc.split(users));
        return scheduleSvc.selectBusy(list.stream().distinct().limit(101).toList(), ScheduleSvc.split(rsnos), day, ssno);
    }

    /**
     * 참석 여부 회신. sastatus 1:수락, 2:거절
     */
    @PostMapping("/scheduleReplySave")
    public String scheduleReplySave(HttpServletRequest request, AttendeeVO attendee, ModelMap modelMap) {
        attendee.setUserno(userno(request));
        attendee.setSastatus("1".equals(attendee.getSastatus()) ? "1" : "2");
        if (!scheduleSvc.updateAttendeeReply(attendee, request.getSession().getAttribute("usernm").toString())) {
            return "common/noAuth";
        }
        modelMap.addAttribute("url", "scheduleList");
        return "common/formClose";
    }

    /**
     * 읽기.
     */
    @GetMapping("/scheduleSummary")
    public String scheduleSummary(HttpServletRequest request, ScheduleVO scheduleVO, String cddate, ModelMap modelMap) {
        scheduleVO.setUserno(request.getSession().getAttribute("userno").toString());
        ScheduleVO scheduleInfo = scheduleSvc.selectScheduleOneForRead(scheduleVO);
        
        modelMap.addAttribute("scheduleInfo", scheduleInfo);
        modelMap.addAttribute("cddate", cddate);
        
        return "schedule/ScheduleSummary";
    }
    /**
     * 읽기.
     */
    @GetMapping("/scheduleRead")
    public String scheduleRead(HttpServletRequest request, ScheduleVO scheduleVO, String cddate, ModelMap modelMap) {
        scheduleVO.setUserno(userno(request));
        ScheduleVO scheduleInfo = scheduleSvc.selectScheduleOneForRead(scheduleVO);
        if (scheduleInfo == null) {
            return "common/noAuth";
        }

        modelMap.addAttribute("scheduleInfo", scheduleInfo);
        modelMap.addAttribute("cddate", cddate != null && cddate.matches("\\d{4}-\\d{2}-\\d{2}") ? cddate : null);
        modelMap.addAttribute("attendeeList", scheduleSvc.selectAttendeeList(scheduleInfo.getSsno()));
        modelMap.addAttribute("resourceList", reserveSvc.selectScheduleResource(scheduleInfo.getSsno()));
        
        return "schedule/ScheduleRead";
    }
    
    /**
     * 삭제. cddate가 있으면 그 회차만 삭제한다.
     */
    @PostMapping("/scheduleDelete")
    public String scheduleDelete(HttpServletRequest request, ScheduleVO scheduleVO, String cddate, ModelMap modelMap) {
        if (!canEdit(request, scheduleSvc.selectScheduleOne(scheduleVO))) {
            return "common/noAuth";
        }
        if (empty(cddate)) {
            scheduleSvc.deleteSchedule(scheduleVO, userno(request));
        } else {
            scheduleSvc.deleteScheduleDate(scheduleVO.getSsno(), cddate, userno(request));
        }
        
        modelMap.addAttribute("url", "scheduleList");
        modelMap.addAttribute("deleted", true);
        return "common/formClose";
    }

    /* =============================================================== 외부 캘린더 */

    /**
     * 구독 주소와 가져오기 화면(팝업).
     */
    @GetMapping("/scheduleIcal")
    public String scheduleIcal(HttpServletRequest request, ModelMap modelMap) {
        String key = icalSvc.selectKey(userno(request));
        if (key != null) {
            String url = request.getRequestURL().toString();
            modelMap.addAttribute("feedUrl", url.substring(0, url.lastIndexOf('/')) + "/calendarFeed?key=" + key);
        }
        return "schedule/ScheduleIcal";
    }

    /**
     * 구독 주소를 새로 만들거나(use=Y) 없앤다. 예전 주소는 바로 쓸 수 없게 된다. Ajax
     */
    @PostMapping("/scheduleIcalSave")
    public String scheduleIcalSave(HttpServletRequest request, String use, ModelMap modelMap) {
        icalSvc.updateKey(userno(request), "Y".equals(use));
        return scheduleIcal(request, modelMap);
    }

    /**
     * 구글 캘린더, 아웃룩 등에서 읽어 가는 주소. 로그인하지 않으므로 키로 사용자를 확인한다.
     */
    @GetMapping("/calendarFeed")
    public void calendarFeed(HttpServletResponse response, String key) throws IOException {
        String ical = icalSvc.makeFeed(key);
        if (ical == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType("text/calendar; charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Content-Disposition", "inline; filename=\"groupware.ics\"");
        response.getWriter().write(ical);
    }

    /**
     * .ics 파일 가져오기. 개인 일정으로 저장한다. Ajax
     */
    @PostMapping("/scheduleImport")
    @ResponseBody
    public Map<String, ?> scheduleImport(HttpServletRequest request, MultipartFile uploadfile) throws IOException {
        if (uploadfile == null || uploadfile.isEmpty() || uploadfile.getSize() > IcalSvc.MAX_SIZE) {
            throw new UserError("2MB 이하의 .ics 파일을 선택해 주세요.");
        }
        return Map.of("msg", icalSvc.importFile(userno(request), new String(uploadfile.getBytes(), StandardCharsets.UTF_8)));
    }
}
