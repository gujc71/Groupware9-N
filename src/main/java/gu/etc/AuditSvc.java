package gu.etc;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

/**
 * 감사 기록: 로그인, 첨부파일 다운로드, 관리자 작업.
 */
@Service
public class AuditSvc {
    static final Logger LOGGER = LoggerFactory.getLogger(AuditSvc.class);
    static final int MAX_LENGTH = 500;

    private final AlertMapper alertMapper;

    public AuditSvc(AlertMapper alertMapper) {
        this.alertMapper = alertMapper;
    }

    /**
     * 로그인한 사용자의 작업 기록. 기록하지 못해도 작업은 계속한다.
     */
    public void insertAudit(HttpServletRequest request, String autype, String contents) {
        HttpSession session = request.getSession(false);
        Object userno = session == null ? null : session.getAttribute("userno");
        Object usernm = session == null ? null : session.getAttribute("usernm");
        insertAudit(request, autype, contents, userno == null ? null : userno.toString(), usernm == null ? null : usernm.toString());
    }

    public void insertAudit(HttpServletRequest request, String autype, String contents, String userno, String usernm) {
        AuditVO param = new AuditVO();
        param.setUserno(userno);
        param.setUsernm(cut(usernm, 20));
        param.setAutype(autype);
        param.setAucontents(cut(contents, MAX_LENGTH));
        param.setAuip(request.getRemoteAddr());
        try {
            alertMapper.insertAudit(param);
        } catch (DataAccessException ex) {
            LOGGER.error("insertAudit", ex);
        }
    }

    private String cut(String str, int length) {
        return str == null || str.length() <= length ? str : str.substring(0, length);
    }

    public Integer selectAuditCount(AuditSearchVO param) {
        return alertMapper.selectAuditCount(param);
    }

    public List<?> selectAuditList(AuditSearchVO param) {
        return alertMapper.selectAuditList(param);
    }
}
