package gu.messenger;

import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import gu.common.SearchVO;
import gu.etc.AuditSvc;

/**
 * 메신저 관리: 운영 설정, 메시지 열람 신청과 승인. 관리자만 사용한다. (AdminInterceptor)
 */
@Controller
public class MessengerAdminCtr {
    private final MessengerAdminSvc messengerAdminSvc;
    private final AuditSvc auditSvc;

    public MessengerAdminCtr(MessengerAdminSvc messengerAdminSvc, AuditSvc auditSvc) {
        this.messengerAdminSvc = messengerAdminSvc;
        this.auditSvc = auditSvc;
    }

    @GetMapping("/adminMessenger")
    public String adminMessenger(ModelMap modelMap) {
        modelMap.addAttribute("config", messengerAdminSvc.selectConfig());
        modelMap.addAttribute("listview", messengerAdminSvc.selectRequestList());
        return "admin/messenger/Messenger";
    }

    @PostMapping("/adminMessengerSave")
    @ResponseBody
    public String adminMessengerSave(@RequestParam Map<String, String> param) {
        messengerAdminSvc.saveConfig(param);
        return "OK";
    }

    @PostMapping("/adminMessengerRequestSave")
    @ResponseBody
    public String adminMessengerRequestSave(HttpServletRequest request, AuditRequestVO param) {
        param.setUserno(getUserno(request));
        messengerAdminSvc.insertRequest(param);
        return "OK";
    }

    @PostMapping("/adminMessengerApprove")
    @ResponseBody
    public String adminMessengerApprove(HttpServletRequest request, Integer rqno, String approve) {
        messengerAdminSvc.updateRequest(rqno, getUserno(request), "Y".equals(approve));
        return "OK";
    }

    /**
     * 승인된 메시지 조회.
     */
    @GetMapping("/adminMessengerAuditList")
    public String adminMessengerAuditList(HttpServletRequest request, SearchVO searchVO, Integer rqno, ModelMap modelMap) {
        AuditRequestVO audit = messengerAdminSvc.selectApproved(rqno, getUserno(request));
        searchVO.defaultRows(MessengerAdminSvc.AUDIT_PAGE);
        searchVO.pageCalculate(messengerAdminSvc.selectAuditCount(audit));
        auditSvc.insertAudit(request, "메시지 열람", describe(audit) + ", " + searchVO.getPage() + "쪽");

        modelMap.addAttribute("audit", audit);
        modelMap.addAttribute("searchVO", searchVO);
        modelMap.addAttribute("listview", messengerAdminSvc.selectAuditList(audit, searchVO.getRowStart() - 1, searchVO.getDisplayRowCount()));
        return "admin/messenger/MessengerAudit";
    }

    private String describe(AuditRequestVO audit) {
        return "신청 " + audit.getRqno() + ": " + audit.getTargetnm() + " " + audit.getFromdate() + "~" + audit.getTodate();
    }

    private String getUserno(HttpServletRequest request) {
        return request.getSession().getAttribute("userno").toString();
    }
}
