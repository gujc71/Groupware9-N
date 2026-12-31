package gu.mail;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;

import org.eclipse.angus.mail.imap.IMAPStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import gu.admin.ui.UiSvc;
import gu.etc.AlertSvc;

/**
 * 새 메일이 왔는지 확인해서 알린다. 메일은 가져오지 않고 안 읽은 메일의 수와 마지막 번호만 저장한다.
 */
@Component
public class MailWatcher implements DisposableBean {
    static final Logger LOGGER = LoggerFactory.getLogger(MailWatcher.class);

    private final MailSvc mailSvc;
    private final ImapPool imapPool;
    private final AlertSvc alertSvc;
    private final UiSvc uiSvc;

    public MailWatcher(MailSvc mailSvc, ImapPool imapPool, AlertSvc alertSvc, UiSvc uiSvc) {
        this.mailSvc = mailSvc;
        this.imapPool = imapPool;
        this.alertSvc = alertSvc;
        this.uiSvc = uiSvc;
    }

    private final Set<String> running = ConcurrentHashMap.newKeySet();
    private final ExecutorService pool = Executors.newFixedThreadPool(3, r -> {
        Thread thread = new Thread(r, "mailWatcher");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * 10분마다 확인한다. 메일 메뉴를 끄면 하지 않는다. 앞에서 시작한 확인이 끝나지 않은 계정은 건너뛴다.
     */
    @Scheduled(fixedDelay = 600_000, initialDelay = 120_000)
    public void checkAll() {
        if (!uiSvc.isOn("mail")) {
            return;
        }
        for (MailAccountVO account : mailSvc.selectMailWatchList()) {
            if (!running.add(account.getEmino())) {
                continue;
            }
            pool.execute(() -> {
                try {
                    check(account);
                } catch (AuthenticationFailedException ex) {
                    LOGGER.warn("mailWatcher: login failed, emino={}", account.getEmino());
                    alertSvc.insertAlert(List.of(account.getUserno()), "메일", "메일 계정에 로그인하지 못했습니다. 비밀번호를 확인해 주세요: " + account.getEmiuser(), "mailAccountList", null);
                } catch (MessagingException | IOException | RuntimeException ex) {
                    LOGGER.warn("mailWatcher: emino={}, {}", account.getEmino(), ex.toString());
                } finally {
                    running.remove(account.getEmino());
                }
            });
        }
    }

    private void check(MailAccountVO account) throws MessagingException, IOException {
        ImapClient.Check result;
        // 모든 사용자의 접속을 유지하지 않도록 보관하지 않고 바로 끊는다
        IMAPStore store = imapPool.connect(account);
        try {
            result = ImapClient.check(store);
        } finally {
            ImapPool.close(store);
        }
        boolean first = account.getLastuid() == null || account.getUidvalid() == null || account.getUidvalid() != result.uidvalidity();
        // 서버가 여러 대이거나 화면에서 먼저 확인했으면 false
        boolean changed = mailSvc.updateMailCheck(account.getEmino(), result.uidvalidity(), result.last(), result.unseen().length);
        long arrived = first ? 0 : Arrays.stream(result.unseen()).filter(uid -> uid > account.getLastuid()).count();
        if (changed && arrived > 0) {
            alertSvc.push(List.of(account.getUserno()), "메일", "새 메일 " + arrived + "통이 왔습니다.", "receiveMailList");
        }
    }

    @Override
    public void destroy() {
        pool.shutdownNow();
    }
}
