package gu.reserve;

import java.time.DateTimeException;
import java.time.LocalDate;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import gu.common.UserError;

/**
 * 자원 예약. /admin으로 시작하는 것은 관리자(예약 권한)만.
 */
@Controller
public class ReserveCtr {

    private final ReserveSvc reserveSvc;

    public ReserveCtr(ReserveSvc reserveSvc) {
        this.reserveSvc = reserveSvc;
    }

    private static String userno(HttpServletRequest request) {
        return request.getSession().getAttribute("userno").toString();
    }

    /**
     * 수정/취소 권한: 예약한 사람, 관리자와 예약 관리 권한.
     */
    private static boolean canEdit(HttpServletRequest request, ReserveVO reserve) {
        Object perm = request.getSession().getAttribute("adminperm");
        return reserve != null && (userno(request).equals(reserve.getUserno()) || "A".equals(request.getSession().getAttribute("userrole"))
                || (perm != null && perm.toString().contains("R")));
    }

    @GetMapping("/reserveList")
    public String reserveList(HttpServletRequest request, String date, ModelMap modelMap) {
        LocalDate day;
        try {
            day = date == null || date.isEmpty() ? LocalDate.now() : LocalDate.parse(date);
        } catch (DateTimeException ex) {
            day = LocalDate.now();
        }
        modelMap.addAttribute("date", day.toString());
        modelMap.addAttribute("prevDate", day.minusDays(1));
        modelMap.addAttribute("nextDate", day.plusDays(1));
        modelMap.addAttribute("dayofweek", day.getDayOfWeek().getValue() % 7);
        modelMap.addAttribute("startHour", ReserveSvc.START_HOUR);
        modelMap.addAttribute("endHour", ReserveSvc.END_HOUR);
        modelMap.addAttribute("listview", reserveSvc.selectTimeTable(day));
        modelMap.addAttribute("myList", reserveSvc.selectMyReserve(userno(request)));
        return "reserve/ReserveList";
    }

    /**
     * 예약 등록/수정. 다른 사람의 예약은 내용만 보여준다.
     */
    @GetMapping("/reserveForm")
    public String reserveForm(HttpServletRequest request, ReserveVO reserve, ModelMap modelMap) {
        boolean edit = true;
        if (reserve.getRvno() != null && !"".equals(reserve.getRvno())) {
            reserve = reserveSvc.selectReserveOne(reserve.getRvno());
            if (reserve == null) {
                throw new UserError("취소된 예약입니다.");
            }
            edit = canEdit(request, reserve);
        } else if (reserve.getRvstart() == null) {
            LocalDate today = LocalDate.now();
            reserve.setRvstart(today + "T09:00");
            reserve.setRvend(today + "T10:00");
        }
        modelMap.addAttribute("reserve", reserve);
        modelMap.addAttribute("canEdit", edit);
        modelMap.addAttribute("canChange", edit && reserve.getSsno() == null);      // 일정과 함께 예약한 것은 일정에서 바꾼다
        modelMap.addAttribute("resourceList", reserveSvc.selectResourceList(true));
        return "reserve/ReserveForm";
    }

    @PostMapping("/reserveSave")
    public String reserveSave(HttpServletRequest request, @Valid ReserveVO reserve, ModelMap modelMap) {
        if (reserve.getRvno() != null && !"".equals(reserve.getRvno())) {
            ReserveVO old = reserveSvc.selectReserveOne(reserve.getRvno());
            if (!canEdit(request, old)) {
                return "common/noAuth";
            }
            if (old.getSsno() != null) {
                throw new UserError("일정과 함께 등록한 예약입니다. 일정에서 수정해 주세요.");
            }
        }
        reserve.setUserno(userno(request));
        reserve.setSsno(null);
        reserveSvc.saveReserve(reserve);
        modelMap.addAttribute("url", "reserveList?date=" + reserve.getRvstart().substring(0, 10));
        return "common/formClose";
    }

    @PostMapping("/reserveDelete")
    public String reserveDelete(HttpServletRequest request, String rvno, ModelMap modelMap) {
        ReserveVO reserve = reserveSvc.selectReserveOne(rvno);
        if (!canEdit(request, reserve)) {
            return "common/noAuth";
        }
        reserveSvc.deleteReserve(rvno);
        modelMap.addAttribute("url", "reserveList?date=" + reserve.getRvstart().substring(0, 10));
        return "common/formClose";
    }

    /* =============================================================== 자원 관리 */

    @GetMapping("/adminResourceList")
    public String adminResourceList(ModelMap modelMap) {
        modelMap.addAttribute("listview", reserveSvc.selectResourceList(false));
        return "reserve/AdminResourceList";
    }

    @GetMapping("/adminResourceForm")
    public String adminResourceForm(String rsno, ModelMap modelMap) {
        ResourceVO resource = rsno == null ? null : reserveSvc.selectResourceOne(rsno);
        if (resource == null) {
            resource = new ResourceVO();
            resource.setRstype("1");
            resource.setUseflag("Y");
        }
        modelMap.addAttribute("resource", resource);
        return "reserve/AdminResourceForm";
    }

    @PostMapping("/adminResourceSave")
    public String adminResourceSave(@Valid ResourceVO resource, ModelMap modelMap) {
        if (resource.getRstype() == null || !resource.getRstype().matches("[123]")) {
            resource.setRstype("1");
        }
        String capacity = resource.getRscapacity() == null ? "" : resource.getRscapacity().trim();
        if (!capacity.matches("\\d{0,5}")) {
            throw new UserError("수용 인원은 숫자로 입력해 주세요.");
        }
        resource.setRscapacity(capacity.isEmpty() ? null : capacity);
        resource.setUseflag("Y".equals(resource.getUseflag()) ? "Y" : "N");
        reserveSvc.saveResource(resource);
        modelMap.addAttribute("url", "adminResourceList");
        return "common/formClose";
    }

    @PostMapping("/adminResourceDelete")
    public String adminResourceDelete(String rsno, ModelMap modelMap) {
        reserveSvc.deleteResource(rsno);
        modelMap.addAttribute("url", "adminResourceList");
        return "common/formClose";
    }
}
