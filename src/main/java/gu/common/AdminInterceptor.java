package gu.common;

import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import gu.etc.AuditSvc;

/**
 * 관리 화면에서 한 작업을 기록한다. 권한은 SecurityConfig에서 확인한다.
 */
@Component
public class AdminInterceptor implements HandlerInterceptor {
    private final AuditSvc auditSvc;

    public AdminInterceptor(AuditSvc auditSvc) {
        this.auditSvc = auditSvc;
    }

    /**
     * 자료를 바꾼 작업을 기록한다. 비밀번호와 긴 내용은 남기지 않는다.
     */
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception ex) {
        if (!CsrfFilter.isChange(req.getServletPath())) {
            return;
        }
        String params = req.getParameterMap().entrySet().stream()
                .filter(e -> !e.getKey().matches("(?i).*(pw|password|contents|fields|memo).*"))
                .map(e -> e.getKey() + "=" + String.join(",", e.getValue()))
                .collect(Collectors.joining(", "));
        auditSvc.insertAudit(req, "관리", req.getServletPath().substring(1) + (ex == null ? "" : " (오류)") + " " + params);
    }

}
