package gu.etc;

/**
 * 메뉴 배지(알림, 결재 대기, 안 읽은 메시지와 메일 수). 화면(JSP)에서 처음 읽을 때 한 번만 조회한다.
 * 메뉴가 없는 화면, Ajax, redirect에서는 읽지 않으므로 조회하지 않는다.
 */
public class MenuBadge {
    private final EtcSvc etcSvc;
    private final String userno;
    private final boolean hidden;
    private Integer alertCount;
    private Integer signCount;
    private Integer msgCount;
    private Integer mailCount;

    /**
     * hidden: 메뉴가 보이지 않는 별창. 조회하지 않고 0으로 한다.
     */
    public MenuBadge(EtcSvc etcSvc, String userno, boolean hidden) {
        this.etcSvc = etcSvc;
        this.userno = userno;
        this.hidden = hidden;
    }

    public Integer getAlertCount() {
        if (alertCount == null) {
            alertCount = hidden ? 0 : etcSvc.selectAlertCount(userno);
        }
        return alertCount;
    }

    public Integer getSignCount() {
        if (signCount == null) {
            signCount = hidden ? 0 : etcSvc.selectSignWaitCount(userno);
        }
        return signCount;
    }

    public Integer getMsgCount() {
        if (msgCount == null) {
            msgCount = hidden ? 0 : etcSvc.selectUnreadCount(userno);
        }
        return msgCount;
    }

    public Integer getMailCount() {
        if (mailCount == null) {
            mailCount = hidden ? 0 : etcSvc.selectMailUnreadCount(userno);
        }
        return mailCount;
    }
}
