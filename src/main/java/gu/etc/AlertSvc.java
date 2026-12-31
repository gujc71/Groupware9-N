package gu.etc;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import gu.admin.ui.UiSvc;
import gu.common.Field3VO;
import gu.messenger.MessengerNotifier;

/**
 * 통합 알림. 저장한 알림은 화면 위의 종 아이콘에 표시하고, 접속 중인 사용자에게는 바로 알려준다.
 */
@Service
public class AlertSvc {
    static final int MAX_TITLE = 200;

    private final AlertMapper alertMapper;
    private final EtcSvc etcSvc;
    private final MessengerNotifier messengerNotifier;
    private final UiSvc uiSvc;

    public AlertSvc(AlertMapper alertMapper, EtcSvc etcSvc, @Lazy MessengerNotifier messengerNotifier, UiSvc uiSvc) {
        this.alertMapper = alertMapper;
        this.etcSvc = etcSvc;
        this.messengerNotifier = messengerNotifier;
        this.uiSvc = uiSvc;
    }

    /**
     * 알림 저장. 보낸 사람 본인에게는 보내지 않는다. fromno가 null이면 시스템 알림. 끈 메뉴의 알림은 저장하지 않는다
     */
    public void insertAlert(Collection<String> usernos, String altype, String title, String url, String fromno) {
        Set<String> users = new LinkedHashSet<String>(usernos);
        users.remove(fromno);
        if (users.isEmpty() || !uiSvc.isUrlOn(url)) {
            return;
        }
        AlertVO param = new AlertVO();
        param.setAltype(altype);
        param.setAltitle(title.length() > MAX_TITLE ? title.substring(0, MAX_TITLE) : title);
        param.setAlurl(url);
        param.setFromno(fromno);
        for (String userno : users) {
            param.setUserno(userno);
            alertMapper.insertAlert(param);
        }
        push(users, altype, param.getAltitle(), url);
    }

    /**
     * 접속 중인 사용자에게 바로 표시한다. 결재와 댓글처럼 따로 저장하는 알림은 이것만 호출한다. 트랜잭션 안에서는 커밋한 뒤에 보낸다.
     */
    public void push(Collection<String> usernos, String altype, String title, String url) {
        if (!uiSvc.isUrlOn(url)) {
            return;
        }
        Set<String> users = Set.copyOf(usernos);
        afterCommit(() -> {
            users.forEach(etcSvc::clearAlertCount);
            messengerNotifier.sendAlert(users, altype, title, url);
        });
    }

    /**
     * 커밋하기 전에 알리면 받는 화면에서 아직 저장되지 않은 자료를 조회하게 된다.
     */
    public static void afterCommit(Runnable task) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            task.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                task.run();
            }
        });
    }

    /**
     * 읽지 않은 알림. 열 수 없는 화면(끈 메뉴)의 알림은 제외한다.
     */
    public List<AlertVO> selectAlertList(String userno) {
        return etcSvc.selectCommonAlertList(userno);
    }

    /**
     * 읽음 처리하고 열 화면을 반환. 본인의 알림이 아니면 null
     */
    public String updateAlertRead(String alno, String userno) {
        Field3VO param = new Field3VO(alno, userno, null);
        String url = alertMapper.selectAlertUrl(param);
        alertMapper.updateAlertRead(param);
        etcSvc.clearAlertCount(userno);
        return url;
    }

    public void updateAlertReadAll(String userno) {
        alertMapper.updateAlertReadAll(userno);
        etcSvc.clearAlertCount(userno);
    }
}
