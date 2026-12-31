package gu.etc;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import gu.admin.ui.UiSvc;
import gu.board.BoardSearchVO;
import gu.common.TtlCache;
import gu.mail.MailAccountMapper;
import gu.messenger.MessengerMapper;
import gu.sign.SignMapper;

@Service
public class EtcSvc {

    private final AlertMapper alertMapper;
    private final EtcMapper etcMapper;
    private final MailAccountMapper mailAccountMapper;
    private final MessengerMapper messengerMapper;
    private final SignMapper signMapper;    
    private final UiSvc uiSvc;

    public EtcSvc(AlertMapper alertMapper, EtcMapper etcMapper, MailAccountMapper mailAccountMapper, MessengerMapper messengerMapper,
            SignMapper signMapper, UiSvc uiSvc) {
        this.alertMapper = alertMapper;
        this.etcMapper = etcMapper;
        this.mailAccountMapper = mailAccountMapper;
        this.messengerMapper = messengerMapper;
        this.signMapper = signMapper;
        this.uiSvc = uiSvc;
    }

    // 알림 건수는 거의 모든 화면에서 조회하므로 잠시 보관한다.
    private final TtlCache<String, Integer> alertCache = new TtlCache<String, Integer>(30);
    private final TtlCache<String, List<ClassCodeVO>> codeCache = new TtlCache<String, List<ClassCodeVO>>(600);

    /**
     * 안 읽은 메시지 수.
     */
    public Integer selectUnreadCount(String param) {
        return messengerMapper.selectUnreadCount(param);
    }

    /**
     * 안 읽은 메일 수.
     */
    public Integer selectMailUnreadCount(String param) {
        return mailAccountMapper.selectMailUnreadCount(param);
    }

    /**
     * 내가 결재할 차례인 문서 수.
     */
    public Integer selectSignWaitCount(String param) {
        return signMapper.selectSignWaitCount(param);
    }

    /**
     * 알림 수. 끈 메뉴의 알림은 세지 않는다.
     */
    public Integer selectAlertCount(String param) {
        return alertCache.get(param, () -> {
            Integer board = uiSvc.isOn("board") ? etcMapper.selectAlertCount(param) : 0;
            Integer sign = uiSvc.isOn("sign") ? signMapper.selectSignAlertCount(param) : 0;
            Integer common = uiSvc.selectUi().getOn().containsValue(false) ? selectCommonAlertList(param).size() : alertMapper.selectCommonAlertCount(param);
            return board + sign + common;
        });
    }

    /**
     * 결재와 게시판을 제외한 읽지 않은 알림. 끈 메뉴의 알림은 제외한다.
     */
    public List<AlertVO> selectCommonAlertList(String param) {
        return alertMapper.selectCommonAlertList(param).stream().filter(alert -> uiSvc.isUrlOn(alert.getAlurl())).toList();
    }

    public void clearAlertCount(String userno) {
        alertCache.remove(userno);
    }
    
    /**
     * 모든 사용자의 알림 수. 사용하는 메뉴가 바뀌면 세는 알림도 달라진다.
     */
    public void clearAlertCount() {
        alertCache.clear();
    }

    /**
     * 사용자의 현재 부서번호.
     */
    public String selectDeptno(String userno) {
        return etcMapper.selectUserDeptno(userno);
    }

    /**
     * 읽지 않은 결재 알림.
     */
    public List<?> selectSignAlertList(String param) {
        return uiSvc.isOn("sign") ? signMapper.selectSignAlertList(param) : List.of();
    }

    public List<?> selectRecentAlertList(String param) {
        return uiSvc.isOn("board") ? etcMapper.selectRecentAlertList(param) : List.of();
    }

    public List<?> selectAlertList(String param) {
        return uiSvc.isOn("board") ? etcMapper.selectAlertList(param) : List.of();
    }
    
    public Integer selectUserPostCount(BoardSearchVO param) {
        return etcMapper.selectUserPostCount(param);
    }
    
    public List<?> selectUserPostList(BoardSearchVO param) {
        return etcMapper.selectUserPostList(param);
    }
    
    /**
     * 첨부파일을 볼 수 있는지 여부. 첨부로 등록되지 않은 파일(사진, 본문 이미지)이면 null
     */
    public Boolean selectFileAuth(String realname, String userno) {
        Integer auth = etcMapper.selectFileAuth(Map.of("realname", realname, "userno", userno));
        return auth == null ? null : auth == 1;
    }

    public List<ClassCodeVO> selectClassCode(String param) {
        return codeCache.get(param, () -> etcMapper.selectClassCode(param));
    }

    public void clearClassCode() {
        codeCache.clear();
    }
    
}
