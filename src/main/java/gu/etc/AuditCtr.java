package gu.etc;

import java.time.LocalDate;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuditCtr {

    private final AuditSvc auditSvc;

    public AuditCtr(AuditSvc auditSvc) {
        this.auditSvc = auditSvc;
    }

    /**
     * 감사 기록. 기간이 없으면 최근 7일
     */
    @GetMapping("/adminAuditList")
    public String auditList(AuditSearchVO searchVO, ModelMap modelMap) {
        LocalDate today = LocalDate.now();
        if (!isDate(searchVO.getFromdate())) {
            searchVO.setFromdate(today.minusDays(7).toString());
        }
        if (!isDate(searchVO.getTodate())) {
            searchVO.setTodate(today.toString());
        }
        searchVO.defaultRows(30);
        searchVO.pageCalculate(auditSvc.selectAuditCount(searchVO));

        modelMap.addAttribute("searchVO", searchVO);
        modelMap.addAttribute("listview", auditSvc.selectAuditList(searchVO));

        return "admin/audit/AuditList";
    }

    private boolean isDate(String str) {
        return str != null && str.matches("\\d{4}-\\d{2}-\\d{2}");
    }
}
