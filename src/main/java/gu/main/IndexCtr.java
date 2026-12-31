package gu.main;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.WeekFields;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;

import gu.admin.ui.UiSvc;
import gu.admin.ui.UiVO;
import gu.attend.AttendSvc;
import gu.common.DateVO;
import gu.schedule.ScheduleDetailVO;
import gu.schedule.ScheduleSvc;

@Controller 
public class IndexCtr {
    private final IndexSvc indexSvc;
    private final ScheduleSvc scheduleSvc;
    private final AttendSvc attendSvc;
    private final UiSvc uiSvc;

    public IndexCtr(IndexSvc indexSvc, ScheduleSvc scheduleSvc, AttendSvc attendSvc, UiSvc uiSvc) {
        this.indexSvc = indexSvc;
        this.scheduleSvc = scheduleSvc;
        this.attendSvc = attendSvc;
        this.uiSvc = uiSvc;
    }
    
    /**
     * main page. 
     */
    @GetMapping({"/", "/index"})
    public String index(HttpServletRequest request, ModelMap modelMap) {
        String userno = request.getSession().getAttribute("userno").toString();

        UiVO ui = uiSvc.selectUi();

        // 표시할 카드(화면 설정)의 자료만 조회한다
        for (String card : ui.getCards()) {
            switch (card) {
                case "calendar" -> setWeekCalendar(userno, LocalDate.now(), modelMap);
                case "attend" -> modelMap.addAttribute("attendToday", attendSvc.selectWorkDays(userno, LocalDate.now(), LocalDate.now()).get(0));
                case "summary" -> setSummary(userno, ui.getOn(), modelMap);
                case "sign" -> modelMap.addAttribute("signList", indexSvc.selectRecentSign(userno));
                case "schedule" -> modelMap.addAttribute("upcomingScheduleList", indexSvc.selectUpcomingScheduleList(userno));
                case "project" -> modelMap.addAttribute("projectList", indexSvc.selectRecentProject(userno));
                case "news" -> modelMap.addAttribute("listview", indexSvc.selectRecentNews(userno));
                case "notice" -> modelMap.addAttribute("noticeList", indexSvc.selectNoticeListTop5(userno));
                case "timeline" -> modelMap.addAttribute("timelineList", indexSvc.selectTimeLine(userno));
                default -> { }
            }
        }

        return "main/index";
    }

    private void setSummary(String userno, Map<String, Boolean> on, ModelMap modelMap) {
        if (on.get("sign")) {
            modelMap.addAttribute("mySignCount", indexSvc.selectMySignCount(userno));
        }
        if (on.get("schedule")) {
            modelMap.addAttribute("todayScheduleCount", indexSvc.selectTodayScheduleCount(userno));
        }
        if (on.get("project")) {
            modelMap.addAttribute("myProjectCount", indexSvc.selectMyProjectCount(userno));
        }
    }
    
    /**
     * week calendar in main page. 
     * Ajax.
     */
    @GetMapping("/mainWeekCalendar")
    public String mainWeekCalendar(HttpServletRequest request, ModelMap modelMap) {
        String userno = request.getSession().getAttribute("userno").toString();
        LocalDate day;
        try {
            day = LocalDate.parse(request.getParameter("date"));
        } catch (DateTimeParseException | NullPointerException ex) {
            day = LocalDate.now();
        }
        setWeekCalendar(userno, day, modelMap);
        
        return "main/mainWeekCalendar";
    }
    
    /**
     * 일요일부터 토요일까지 한 주의 일정.
     */
    private void setWeekCalendar(String userno, LocalDate day, ModelMap modelMap) {
        LocalDate first = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        LocalDate next = first.plusWeeks(1);
        Map<String, List<ScheduleDetailVO>> schedules = scheduleSvc.selectScheduleByDate(userno, first.toString(), next.minusDays(1).toString(), null);

        modelMap.addAttribute("month", day.getMonthValue());
        modelMap.addAttribute("week", day.get(WeekFields.SUNDAY_START.weekOfMonth()));
        modelMap.addAttribute("calendarList", first.datesUntil(next).map(date -> new DateVO(date, schedules.get(date.toString()))).toList());
        modelMap.addAttribute("prevWeek", first.minusDays(1).toString());
        modelMap.addAttribute("nextWeek", next.toString());
    }
    
}
