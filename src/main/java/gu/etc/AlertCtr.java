package gu.etc;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AlertCtr {

    private final EtcSvc etcSvc;
    private final AlertSvc alertSvc;

    public AlertCtr(EtcSvc etcSvc, AlertSvc alertSvc) {
        this.etcSvc = etcSvc;
        this.alertSvc = alertSvc;
    }
    
    /**
     * alert 리스트 전체.
     */
    @GetMapping("/alertList")
       public String alertList(HttpServletRequest request, ModelMap modelMap) {
        String userno = request.getSession().getAttribute("userno").toString();
        
        List<?> listview   = etcSvc.selectAlertList(userno);

        modelMap.addAttribute("listview", listview);
        modelMap.addAttribute("signAlertList", etcSvc.selectSignAlertList(userno));
        modelMap.addAttribute("alertList", alertSvc.selectAlertList(userno));
        
        return "etc/alertList";
    }

    /**
     * alert 리스트 Top 5.
     */
    @GetMapping("/alertRecentList")
    public String alertRecentList(HttpServletRequest request, ModelMap modelMap) {
        String userno = request.getSession().getAttribute("userno").toString();
        
        List<?> listview   = etcSvc.selectRecentAlertList(userno);

        modelMap.addAttribute("listview", listview);
        modelMap.addAttribute("signAlertList", etcSvc.selectSignAlertList(userno).stream().limit(5).toList());
        modelMap.addAttribute("alertList", alertSvc.selectAlertList(userno).stream().limit(5).toList());
        
        return "etc/alertRecentList";
    }

    /**
     * 알림을 읽음 처리하고 해당 화면으로 이동.
     */
    @GetMapping("/alertRead")
    public String alertRead(HttpServletRequest request, String alno) {
        String url = alertSvc.updateAlertRead(alno, request.getSession().getAttribute("userno").toString());

        return url == null ? "redirect:/alertList" : "redirect:/" + url;
    }

    /**
     * 결재와 게시판을 제외한 알림을 모두 읽음 처리.
     */
    @PostMapping("/alertReadAllSave")
    public String alertReadAllSave(HttpServletRequest request) {
        alertSvc.updateAlertReadAll(request.getSession().getAttribute("userno").toString());

        return "redirect:/alertList";
    }
    
}
