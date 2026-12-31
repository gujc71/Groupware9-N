package gu.schedule;

import java.time.DateTimeException;
import java.time.LocalDate;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import gu.common.UserError;

/**
 * 공휴일 관리.
 */
@Controller
public class HolidayCtr {

    private final ScheduleSvc scheduleSvc;

    public HolidayCtr(ScheduleSvc scheduleSvc) {
        this.scheduleSvc = scheduleSvc;
    }

    @GetMapping("/adminHolidayList")
    public String adminHolidayList(Integer year, ModelMap modelMap) {
        int yy = year == null || year < 2000 || year > 2100 ? LocalDate.now().getYear() : year;
        modelMap.addAttribute("year", yy);
        modelMap.addAttribute("listview", scheduleSvc.selectHolidayAdminList(yy));
        return "schedule/AdminHolidayList";
    }

    /**
     * 추가. every=Y면 매년
     */
    @PostMapping("/adminHolidaySave")
    public String adminHolidaySave(String date, String shtitle, String every, String off) {
        LocalDate day;
        try {
            day = LocalDate.parse(date);
        } catch (DateTimeException | NullPointerException ex) {
            throw new UserError("날짜를 확인해 주세요.");
        }
        if (shtitle == null || shtitle.isBlank()) {
            throw new UserError("이름을 입력해 주세요.");
        }
        HolidayVO param = new HolidayVO();
        param.setShtitle(shtitle.trim());
        param.setShyear("Y".equals(every) ? null : day.getYear());
        param.setShmonth(day.getMonthValue());
        param.setShdate(day.getDayOfMonth());
        param.setShcolor("Y".equals(off) ? "RED" : "GREEN");
        scheduleSvc.insertHoliday(param);
        return "redirect:/adminHolidayList?year=" + day.getYear();
    }

    @PostMapping("/adminHolidayDelete")
    public String adminHolidayDelete(String shno, Integer year) {
        scheduleSvc.deleteHoliday(shno);
        return "redirect:/adminHolidayList?year=" + year;
    }
}
