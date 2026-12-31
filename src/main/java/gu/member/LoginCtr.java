package gu.member;

import java.util.Locale;
import java.util.Objects;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.support.RequestContextUtils;

import gu.common.RateLimiter;
import gu.common.TotpUtil;
import gu.etc.AuditSvc;
import gu.member.UserVO;
import gu.messenger.PushCtr;
import gu.messenger.PushSvc;

@Controller
public class LoginCtr {    
    private static final Integer cookieExpire = 60 * 60 * 24 * 30; // 1 month
    
    private final MemberSvc memberSvc;
    private final AuditSvc auditSvc;
    private final UserConfigSvc userConfigSvc;
    
    private final PushSvc pushSvc;

    public LoginCtr(MemberSvc memberSvc, AuditSvc auditSvc, UserConfigSvc userConfigSvc, PushSvc pushSvc) {
        this.memberSvc = memberSvc;
        this.auditSvc = auditSvc;
        this.userConfigSvc = userConfigSvc;
        this.pushSvc = pushSvc;
    }

    // 여러 계정을 돌아가며 시도하는 것을 막는다. 회사 전체가 한 IP로 접속할 수 있으므로 실패한 것만 넉넉하게 센다.
    private final RateLimiter failLimit = new RateLimiter(50, 600);

    @Scheduled(fixedDelay = 600_000)
    public void cleanLimit() {
        failLimit.clean();
    }

    /**
     * 로그인화면.
     */
    @GetMapping("/memberLogin")
    public String memberLogin(HttpServletRequest request, ModelMap modelMap) {
        String    userid = getCookie("sid", request);    

        modelMap.addAttribute("userid", userid);

        return "member/memberLogin";
    }
    
    /**
     * 로그인 처리.
     */
    @PostMapping("/memberLoginProcess")
    public String memberLoginProcess(HttpServletRequest request,HttpServletResponse response, LoginVO loginInfo, ModelMap modelMap) {

        if (failLimit.isOver(request.getRemoteAddr())) {
            return tooManyFail(modelMap);
        }
        UserVO memberInfo;
        try {
            memberInfo = memberSvc.login(loginInfo);
        } catch (IllegalArgumentException ex) {
            failLimit.add(request.getRemoteAddr());
            auditSvc.insertAudit(request, "로그인 실패", ex.getMessage(), null, loginInfo.getUserid());
            modelMap.addAttribute("msg", ex.getMessage());
            modelMap.addAttribute("url", "memberLogin");
            return "common/message";
        }
        
        // 승인 대기/비활성 계정은 안내 화면만 보여준다.
        if (!"A".equals(memberInfo.getUserstatus())) {
            setPending(request.getSession(), "waitUserno", memberInfo);
            return "redirect:/accountStatus";
        }

        if ("Y".equals(loginInfo.getRemember())) {
            setCookie("sid", loginInfo.getUserid(), response);
        } else { 
            setCookie("sid", "", response);       
        }

        return finishLogin(request, response, memberInfo);
    }   

    private String tooManyFail(ModelMap modelMap) {
        modelMap.addAttribute("msg", "로그인에 여러 번 실패한 곳에서 접속했습니다. 10분 뒤에 다시 시도해 주세요.");
        modelMap.addAttribute("url", "memberLogin");
        return "common/message";
    }

    /**
     * 비밀번호를 확인한 뒤의 처리. 2단계 인증을 사용하면 인증번호까지 확인해야 로그인이 끝난다.
     */
    private String finishLogin(HttpServletRequest request, HttpServletResponse response, UserVO memberInfo) {
        if (memberSvc.isOtpOn()) {
            HttpSession session = request.getSession();
            setPending(session, "otpUserno", memberInfo);
            session.setAttribute("otpTime", System.currentTimeMillis());
            session.removeAttribute("otpSecret");
            return "redirect:/loginOtp";
        }
        setLoginSession(request, response, memberInfo);
        return "redirect:/" + userConfigSvc.selectHome(memberInfo.getUserno());
    }

    /**
     * 비밀번호는 맞지만 아직 로그인이 끝나지 않은 사용자. key: waitUserno(승인 대기), otpUserno(2단계 인증)
     */
    private void setPending(HttpSession session, String key, UserVO memberInfo) {
        session.setAttribute(key, memberInfo.getUserno());
        session.setAttribute("pendingPwdate", memberInfo.getPwdate());
    }

    /**
     * 기다리는 동안 비밀번호가 바뀌었으면 처음부터 다시 로그인해야 한다.
     */
    private UserVO getPending(HttpSession session, String key) {
        Object userno = session.getAttribute(key);
        UserVO memberInfo = userno == null ? null : memberSvc.selectMemberForSession(userno.toString());
        return memberInfo != null && Objects.equals(memberInfo.getPwdate(), session.getAttribute("pendingPwdate")) ? memberInfo : null;
    }

    /**
     * 2단계 인증: 비밀번호를 확인한 뒤에 인증번호를 입력하는 화면. 인증 앱을 등록하지 않은 계정은 여기에서 등록한다.
     */
    @GetMapping("/loginOtp")
    public String loginOtp(HttpServletRequest request, HttpServletResponse response, ModelMap modelMap) {
        UserVO memberInfo = getOtpUser(request);
        if (memberInfo == null) {
            return "redirect:/memberLogin";
        }
        if (!"Y".equals(memberInfo.getOtpyn())) {
            HttpSession session = request.getSession();
            String secret = (String) session.getAttribute("otpSecret");
            if (secret == null) {       // 번호를 잘못 입력하고 돌아와도 이미 찍은 QR 코드를 쓸 수 있게 한다
                secret = TotpUtil.newSecret();
                session.setAttribute("otpSecret", secret);
            }
            modelMap.addAttribute("secret", secret);
            modelMap.addAttribute("svg", TotpUtil.getQrSvg(memberInfo.getUserid(), secret));
        }
        response.setHeader("Cache-Control", "no-store");
        return "member/loginOtp";
    }

    @PostMapping("/loginOtpProcess")
    public String loginOtpProcess(HttpServletRequest request, HttpServletResponse response, String code, ModelMap modelMap) {
        if (failLimit.isOver(request.getRemoteAddr())) {
            return tooManyFail(modelMap);
        }
        UserVO memberInfo = getOtpUser(request);
        if (memberInfo == null) {
            return "redirect:/memberLogin";
        }
        String userno = memberInfo.getUserno();
        String secret = (String) request.getSession().getAttribute("otpSecret");
        boolean isNew = !"Y".equals(memberInfo.getOtpyn());
        if (isNew && secret == null) {      // 등록 화면을 거치지 않았다
            return "redirect:/loginOtp";
        }
        try {
            if (isNew) {
                memberSvc.insertOtp(userno, secret, code);
            } else {
                memberSvc.checkOtp(userno, code);
            }
        } catch (IllegalArgumentException ex) {
            failLimit.add(request.getRemoteAddr());
            auditSvc.insertAudit(request, "로그인 실패", ex.getMessage(), userno, memberInfo.getUsernm());
            modelMap.addAttribute("msg", ex.getMessage());
            modelMap.addAttribute("url", "loginOtp");
            return "common/message";
        }
        setLoginSession(request, response, memberInfo);
        if (isNew) {
            auditSvc.insertAudit(request, "2단계 인증", "인증 앱 등록");
        }
        return "redirect:/" + userConfigSvc.selectHome(userno);
    }

    /**
     * 비밀번호까지 확인한 사용자. 10분 안에 인증번호를 입력해야 한다. (인증 앱을 설치하고 등록하는 시간 포함)
     */
    private UserVO getOtpUser(HttpServletRequest request) {
        HttpSession session = request.getSession();
        Long time = (Long) session.getAttribute("otpTime");
        if (time == null || System.currentTimeMillis() - time > 10 * 60 * 1000) {
            return null;
        }
        UserVO memberInfo = getPending(session, "otpUserno");
        return memberInfo != null && "A".equals(memberInfo.getUserstatus()) ? memberInfo : null;
    }

    /**
     * 임시 비밀번호로 로그인한 경우의 비밀번호 변경.
     */
    @GetMapping("/passwordChange")
    public String passwordChange() {
        return "member/passwordChange";
    }
    
    /**
     * 로그인 정보를 세션에 저장하고 개인 설정의 언어를 적용.
     */
    private void setLoginSession(HttpServletRequest request, HttpServletResponse response, UserVO memberInfo) {
        memberSvc.insertLogIn(memberInfo.getUserno());

        HttpSession session = request.getSession();
        request.changeSessionId();
        session.removeAttribute("waitUserno");
        session.removeAttribute("otpUserno");
        session.removeAttribute("otpTime");
        session.removeAttribute("otpSecret");
        session.removeAttribute("pendingPwdate");
        session.setAttribute("userid", memberInfo.getUserid());
        session.setAttribute("userrole",memberInfo.getUserrole());
        session.setAttribute("userno",  memberInfo.getUserno());
        session.setAttribute("usernm",  memberInfo.getUsernm());
        session.setAttribute("adminperm", memberInfo.getAdminperm());
        session.setAttribute("pwdate", memberInfo.getPwdate());     // LoginInterceptor
        auditSvc.insertAudit(request, "로그인", request.getHeader("User-Agent"));

        String lang = userConfigSvc.selectConfig(memberInfo.getUserno()).getLang();
        if (!lang.isEmpty()) {
            RequestContextUtils.getLocaleResolver(request).setLocale(request, response, Locale.forLanguageTag(lang));
        }
    }

    /**
     * 승인 대기/비활성 계정 안내. 다시 확인했을 때 승인되었으면 로그인 처리.
     */
    @GetMapping("/accountStatus")
    public String accountStatus(HttpServletRequest request, HttpServletResponse response, ModelMap modelMap) {
        UserVO memberInfo = getPending(request.getSession(), "waitUserno");
        if (memberInfo == null) {
            return "redirect:/memberLogin";
        }
        if ("A".equals(memberInfo.getUserstatus())) {
            return finishLogin(request, response, memberInfo);
        }

        modelMap.addAttribute("userInfo", memberInfo);
        return "member/accountStatus";
    }

    /**
     * 데모 계정 목록. 데모 계정이나 관리자로 로그인한 경우에만 조회된다.
     */
    @GetMapping("/demoUserList")
    public String demoUserList(HttpServletRequest request, ModelMap modelMap) {
        if (!canSwitchDemo(request)) {
            return "common/noAuth";
        }
        modelMap.addAttribute("listview", memberSvc.selectDemoUserList());
        return "etc/demoUserList";
    }

    /**
     * 데모 계정으로 전환. 관리자로 돌아가려면 다시 로그인해야 한다.
     */
    @PostMapping("/demoSwitch")
    @ResponseBody
    public String demoSwitch(HttpServletRequest request, HttpServletResponse response) {
        String userno = request.getParameter("userno");
        if (canSwitchDemo(request)) {
            for (UserVO user : memberSvc.selectDemoUserList()) {
                if (user.getUserno().equals(userno)) {
                    setLoginSession(request, response, user);
                    return "OK";
                }
            }
        }
        return "Fail";
    }

    private boolean canSwitchDemo(HttpServletRequest request) {
        HttpSession session = request.getSession();
        Object userid = session.getAttribute("userid");
        return "A".equals(session.getAttribute("userrole"))
                || (userid != null && userid.toString().startsWith("demo_emp_"));
    }

    /**
     * 로그인 상태 확인 및 세션 유지. Ajax용. 로그인하지 않았으면 LoginInterceptor에서 401을 반환한다.
     */
    @GetMapping("/sessionCheck")
    @ResponseBody
    public String sessionCheck() {
        return "OK";
    }

    /**
     * 로그아웃.
     */
    @GetMapping("/memberLogout")
    public String memberLogout(HttpServletRequest request, ModelMap modelMap) {
        HttpSession session = request.getSession();
        
        String userno = session.getAttribute("userno").toString();
        
        memberSvc.insertLogOut(userno);
        if (session.getAttribute(PushCtr.SESSION_KEY) != null) {    // 다음 사람이 이 PC에서 알림을 보지 않도록 한다
            pushSvc.deleteSub(session.getAttribute(PushCtr.SESSION_KEY).toString(), userno);
        }
        session.invalidate();
        
        return "redirect:/memberLogin";
    }
    
    /** 
     * 사용자가 관리자페이지에 접근하면 오류 출력.
     */
    @GetMapping("/noAuthMessage")
    public String noAuthMessage(HttpServletRequest request) {
        return "common/noAuth";
    }
  
    /*
     * -------------------------------------------------------------------------
     */
    /**
     * 쿠키 저장.     
     */
    public static void setCookie(String cid, String value, HttpServletResponse res) {

        Cookie ck = new Cookie(cid, value);
        ck.setPath("/");
        ck.setHttpOnly(true);
        ck.setMaxAge(cookieExpire);
        res.addCookie(ck);        
    }

    /**
     * 쿠키 가져오기.     
     */
    public static String getCookie(String cid, HttpServletRequest request) {
        String ret = "";

        if (request == null) {
            return ret;
        }
        
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return ret;
        }
        
        for (Cookie ck : cookies) {
            if (ck.getName().equals(cid)) {
                ret = ck.getValue();
                
                ck.setMaxAge(cookieExpire);
                break; 
            }
          }
        return ret; 
    }

}
