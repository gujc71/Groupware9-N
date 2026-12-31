package gu.common;

import java.io.IOException;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import gu.admin.board.BoardGroupSvc;
import gu.etc.EtcSvc;
import gu.etc.MenuBadge;
import gu.member.LoginFilter;
import gu.member.UserConfig;
import gu.member.UserConfigSvc;
import gu.member.UserVO;
import gu.messenger.MessengerAdminSvc;

@Component
public class LoginInterceptor implements HandlerInterceptor {
    private final BoardGroupSvc boardGroupSvc;

    private final EtcSvc etcSvc;

    private final UserConfigSvc userConfigSvc;

    private final MessengerAdminSvc messengerAdminSvc;

    public LoginInterceptor(BoardGroupSvc boardGroupSvc, EtcSvc etcSvc, UserConfigSvc userConfigSvc,
            MessengerAdminSvc messengerAdminSvc) {
        this.boardGroupSvc = boardGroupSvc;
        this.etcSvc = etcSvc;
        this.userConfigSvc = userConfigSvc;
        this.messengerAdminSvc = messengerAdminSvc;
    }

    static final Logger LOGGER = LoggerFactory.getLogger(LoginInterceptor.class);

    /**
     * 화면에 필요한 개인 설정과 메뉴 배지를 전달한다. 로그인했는지는 스프링 시큐리티(SecurityConfig, LoginFilter)가 먼저 확인한다.
     */
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        UserVO user = (UserVO) req.getAttribute(LoginFilter.USER);
        try {
            if ("Y".equals(user.getPwchange()) && !req.getServletPath().matches("/(passwordChange|myPasswordSave|memberLogout|sessionCheck)")) {
                res.sendRedirect("passwordChange");
                return false;
            }
            UserConfig my = userConfigSvc.selectConfig(user.getUserno());
            // 언어를 바꾸면(LocaleChangeInterceptor) 다른 PC에서도 쓰도록 저장한다
            String lang = req.getParameter("lang");
            if (lang != null && !lang.isEmpty() && !lang.equals(my.getLang())) {
                userConfigSvc.saveConfig(user.getUserno(), Map.of("lang", lang));
                my = userConfigSvc.selectConfig(user.getUserno());
            }
            req.setAttribute("my", my);
            req.setAttribute("keepHours", messengerAdminSvc.selectConfig().keephours());     // notify.js
            // 메뉴 배지. 별창(iframe)에서는 메뉴가 숨겨진다. (이 헤더를 보내지 않는 http 접속에서는 별창에서도 조회할 뿐이다)
            req.setAttribute("menuBadge", new MenuBadge(etcSvc, user.getUserno(), "iframe".equals(req.getHeader("Sec-Fetch-Dest"))));
        } catch (IOException ex) {
            LOGGER.error("LoginInterceptor", ex);
            return false;
        }
        
        return true;
    }
    
    /**
     * 화면을 출력하는 요청이면 왼쪽 메뉴(navigation.jsp)에 표시할 게시판 목록을 전달한다.
     */
    public void postHandle(HttpServletRequest req, HttpServletResponse res, Object handler, ModelAndView mv) {
        HttpSession session = req.getSession(false);
        Object userno = session == null ? null : session.getAttribute("userno");
        if (mv != null && userno != null) {      // 로그아웃한 요청에는 사용자가 없다
            req.setAttribute("boardMenuList", boardGroupSvc.selectBoardMenuList(userno.toString()));
        }
    }
    
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception ex) {
    }

}
