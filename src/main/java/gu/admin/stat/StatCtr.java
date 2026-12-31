package gu.admin.stat;

import java.time.LocalDate;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;

import gu.admin.organ.DeptSvc;
import gu.common.CommonUtil;

/**
 * 관리자 통계. 근태와 자원 예약은 담당자도 볼 수 있다(AdminInterceptor).
 */
@Controller
public class StatCtr {

    private final StatSvc statSvc;
    private final DeptSvc deptSvc;

    public StatCtr(StatSvc statSvc, DeptSvc deptSvc) {
        this.statSvc = statSvc;
        this.deptSvc = deptSvc;
    }

    /**
     * 종합 현황
     */
    @GetMapping("/adminStatList")
    public String statList(HttpServletRequest request, StatSearchVO searchVO, ModelMap modelMap) {
        LocalDate from = LocalDate.now().minusDays(StatSvc.TREND_DAYS - 1L);
        searchVO.setFrom(null);
        searchVO.setTo(null);
        searchVO.setDeptno(null);
        clean(request, searchVO, from);
        return view(searchVO, modelMap, statSvc.selectMain(searchVO), "StatMain");
    }

    /**
     * 전자결재. 기간이 없으면 최근 3개월
     */
    @GetMapping("/adminStatSignList")
    public String signList(HttpServletRequest request, StatSearchVO searchVO, ModelMap modelMap) {
        clean(request, searchVO, recentMonths());
        modelMap.addAttribute("delayDays", StatSvc.DELAY_DAYS);
        return view(searchVO, modelMap, statSvc.selectSign(searchVO), "StatSign");
    }

    /**
     * 근태, 연차. 기간이 없으면 최근 3개월
     */
    @GetMapping("/adminStatAttendList")
    public String attendList(HttpServletRequest request, StatSearchVO searchVO, ModelMap modelMap) {
        clean(request, searchVO, recentMonths());
        return view(searchVO, modelMap, statSvc.selectAttend(searchVO), "StatAttend");
    }

    /**
     * 자원 예약. 기간이 없으면 최근 3개월
     */
    @GetMapping("/adminStatReserveList")
    public String reserveList(HttpServletRequest request, StatSearchVO searchVO, ModelMap modelMap) {
        clean(request, searchVO, recentMonths());
        return view(searchVO, modelMap, statSvc.selectReserve(searchVO), "StatReserve");
    }

    /**
     * 보안. 기간이 없으면 최근 30일
     */
    @GetMapping("/adminStatSecurityList")
    public String securityList(HttpServletRequest request, StatSearchVO searchVO, ModelMap modelMap) {
        clean(request, searchVO, LocalDate.now().minusDays(29));
        modelMap.addAttribute("idleDays", StatSvc.IDLE_DAYS);
        return view(searchVO, modelMap, statSvc.selectSecurity(searchVO), "StatSecurity");
    }

    private static LocalDate recentMonths() {
        return LocalDate.now().minusMonths(2).withDayOfMonth(1);
    }

    /**
     * 데모 데이터를 포함할지는 다른 통계 화면에서도 유지한다. 체크를 해제하면 _demo만 전달된다.
     */
    private static void clean(HttpServletRequest request, StatSearchVO searchVO, LocalDate defaultFrom) {
        HttpSession session = request.getSession();
        if (request.getParameter("demo") != null || request.getParameter("_demo") != null) {
            session.setAttribute("statDemo", searchVO.isDemo());
        } else {
            searchVO.setDemo(Boolean.TRUE.equals(session.getAttribute("statDemo")));
        }
        searchVO.clean(defaultFrom);
    }

    private String view(StatSearchVO searchVO, ModelMap modelMap, Map<String, Object> stat, String page) {
        LocalDate today = LocalDate.now();
        modelMap.addAttribute("searchVO", searchVO);
        modelMap.addAttribute("hasDemo", statSvc.hasDemo());
        modelMap.addAttribute("deptSelect", deptSvc.selectUsedDeptList());
        modelMap.addAttribute("today", today);
        modelMap.addAttribute("monthStart", today.withDayOfMonth(1));
        modelMap.addAttribute("recentStart", recentMonths());
        modelMap.addAttribute("yearStart", today.withDayOfYear(1));
        modelMap.addAttribute("stat", stat);
        if (stat.containsKey("chart")) {        // <script> 안에 넣으므로 태그를 만들 수 없게 한다
            modelMap.addAttribute("chartJson", CommonUtil.MAPPER.writeValueAsString(stat.get("chart")).replace("<", "\\u003c"));
        }
        return "admin/stat/" + page;
    }
}
