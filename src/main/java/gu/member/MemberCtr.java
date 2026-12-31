package gu.member;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import gu.admin.organ.UserSvc;
import gu.common.FileUtil;
import gu.common.FileVO;
import gu.common.PasswordUtil;
import gu.common.SearchVO;
import gu.etc.AuditSvc;
import gu.mail.MailSvc;
import gu.messenger.MessengerHandler;

@Controller 
public class MemberCtr {
    private final UserSvc userSvc;

    private final MemberSvc memberSvc;

    private final AuditSvc auditSvc;

    private final MailSvc mailSvc;
    private final UserConfigSvc userConfigSvc;
    private final MessengerHandler messengerHandler;

    public MemberCtr(UserSvc userSvc, MemberSvc memberSvc, AuditSvc auditSvc, MailSvc mailSvc, UserConfigSvc userConfigSvc,
            MessengerHandler messengerHandler) {
        this.userSvc = userSvc;
        this.memberSvc = memberSvc;
        this.auditSvc = auditSvc;
        this.mailSvc = mailSvc;
        this.userConfigSvc = userConfigSvc;
        this.messengerHandler = messengerHandler;
    }

    /**
     * 내정보와 개인 설정. tab: info, security, alert, view, mail
     */
    @GetMapping("/myInfoForm")
    public String myInfoForm(HttpServletRequest request, ModelMap modelMap) {
        String save = request.getParameter("save");

        String userno = request.getSession().getAttribute("userno").toString();
        
        UserVO userInfo = userSvc.selectUserOne(userno);
        
        modelMap.addAttribute("userInfo", userInfo);
        modelMap.addAttribute("save", save);
        String tab = request.getParameter("tab");
        modelMap.addAttribute("tab", tab != null && tab.matches("security|alert|view|mail") ? tab : "info");
        modelMap.addAttribute("alertMenus", UserConfig.ALERTS);
        modelMap.addAttribute("mailAccount", mailSvc.selectMailAccount(userno));
        modelMap.addAttribute("lang", LocaleContextHolder.getLocale().getLanguage());
        
        return "member/myInfoForm";
    }
    
    /**
     * 사용자 저장.
     */
    @PostMapping("/myInfoSave")
    public String myInfoSave(HttpServletRequest request, ModelMap modelMap, @Valid UserVO userInfo) {
        String userno = request.getSession().getAttribute("userno").toString();
        userInfo.setUserno(userno);
        
        FileUtil fs = new FileUtil();
        FileVO fileInfo = fs.saveImage(userInfo.getPhotofile());
        if (fileInfo != null) {
            userInfo.setPhoto(fileInfo.getRealname());
        }
        userSvc.updateUserByMe(userInfo);

        return "redirect:/myInfoForm?save=OK";
    }
    
    /**
     * 개인 설정 저장. alertOn: 화면에 표시할 알림. Ajax. 언어(lang)는 LocaleChangeInterceptor가 바로 적용한다.
     */
    @PostMapping("/myConfigSave")
    @ResponseBody
    public String myConfigSave(HttpServletRequest request, @RequestParam Map<String, String> config, String[] alertOn) {
        String userno = request.getSession().getAttribute("userno").toString();
        userConfigSvc.saveConfig(userno, config);
        userConfigSvc.saveAlert(userno, alertOn == null ? List.of() : Arrays.asList(alertOn));
        return "OK";
    }

    /**
     * 비밀번호 변경. 현재 비밀번호가 맞아야 한다. 이 로그인만 유지하고 다른 기기의 로그인은 끝낸다. (LoginInterceptor)
     */
    @PostMapping("/myPasswordSave")
    @ResponseBody
    public String myPasswordSave(HttpServletRequest request, String oldpw, String userpw) {
        HttpSession session = request.getSession();
        String userno = session.getAttribute("userno").toString();
        String error = PasswordUtil.check(userpw, session.getAttribute("userid").toString());
        if (error == null && !memberSvc.checkPassword(userno, oldpw)) {
            error = "WrongPW";
        }
        if (error == null && userpw.equals(oldpw)) {
            error = "현재 비밀번호와 다른 비밀번호를 입력해 주세요.";
        }
        if (error == null) {
            userSvc.updateUserPassword(userno, userpw, false);
            session.setAttribute("pwdate", memberSvc.selectMemberForSession(userno).getPwdate());
            messengerHandler.closeUser(userno);
            auditSvc.insertAudit(request, "비밀번호 변경", "본인");
        }

        return error == null ? "OK" : error;
    }

    /**
     * 직원조회.
     */
    @GetMapping("/memberSearch")
    public String memberSearch(HttpServletRequest request, SearchVO searchVO, ModelMap modelMap) {
        if (searchVO.getSearchKeyword() != null && !"".equals(searchVO.getSearchKeyword())) {
            searchVO.pageCalculate( memberSvc.selectSearchMemberCount(searchVO) ); // startRow, endRow
            
            List<?> listview = memberSvc.selectSearchMemberList(searchVO);
        
            modelMap.addAttribute("listview", listview);
        }
        modelMap.addAttribute("searchVO", searchVO);
        return "member/memberSearch";
    }
}
