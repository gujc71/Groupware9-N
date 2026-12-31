package gu.common;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import gu.admin.ui.UiSvc;

/**
 * 화면 설정(ui)을 모든 화면에 전달하고, 관리자가 끈 메뉴의 주소를 막는다. 로그인 화면에도 필요하므로 로그인 여부와 관계없이 실행한다.
 */
@Component
public class UiInterceptor implements HandlerInterceptor {
    private final UiSvc uiSvc;

    public UiInterceptor(UiSvc uiSvc) {
        this.uiSvc = uiSvc;
    }

    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws IOException {
        req.setAttribute("ui", uiSvc.selectUi());
        if (uiSvc.isUrlOn(req.getServletPath())) {
            return true;
        }
        if ("/calendarFeed".equals(req.getServletPath())) {     // 사람이 아니라 외부 캘린더가 읽는다
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
            return false;
        }
        throw new UserError("사용하지 않는 메뉴입니다. 관리자에게 문의해 주세요.");       // ErrorAdvice에서 안내
    }
}
