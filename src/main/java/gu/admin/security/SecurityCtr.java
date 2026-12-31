package gu.admin.security;


import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import gu.member.MemberSvc;

/**
 * 보안 설정. 관리자만 사용한다.
 */
@Controller
public class SecurityCtr {
    private final MemberSvc memberSvc;

    public SecurityCtr(MemberSvc memberSvc) {
        this.memberSvc = memberSvc;
    }

    @GetMapping("/adminSecurity")
    public String adminSecurity(ModelMap modelMap) {
        modelMap.addAttribute("otpOn", memberSvc.isOtpOn());
        return "admin/security/Security";
    }

    /**
     * 저장. otp: Y면 모든 계정이 로그인할 때 인증번호를 입력한다. Ajax
     */
    @PostMapping("/adminSecuritySave")
    @ResponseBody
    public String adminSecuritySave(String otp) {
        memberSvc.saveOtpOn("Y".equals(otp));
        return "OK";
    }
}
