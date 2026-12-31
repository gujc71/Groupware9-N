package gu.mail;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;

import org.eclipse.angus.mail.imap.IMAPStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import gu.common.CryptoUtil;

/**
 * 메일 서버(IMAP) 접속. 화면에서 요청할 때마다 로그인하면 느리므로 접속을 잠시 보관했다가 다시 사용한다.
 */
@Component
public class ImapPool implements DisposableBean {
    static final Logger LOGGER = LoggerFactory.getLogger(ImapPool.class);
    static final int MAX = 3;                       // 계정당 동시 접속 수. 메일 서버가 제한한다 (Gmail 15개)
    static final long IDLE = 3 * 60 * 1000;         // 사용하지 않는 접속을 보관하는 시간
    static final long CHECK = 20 * 1000;            // 이보다 오래 쉰 접속은 끊겼는지 확인하고 사용한다

    @FunctionalInterface
    public interface Work<T> {
        T run(IMAPStore store) throws MessagingException, IOException;
    }

    private record Conn(IMAPStore store, String key, long used) {}

    private static class Slot {
        final Semaphore permits = new Semaphore(MAX, true);
        final Deque<Conn> idle = new ArrayDeque<Conn>();
    }

    private final MailAccountMapper mailAccountMapper;

    public ImapPool(MailAccountMapper mailAccountMapper) {
        this.mailAccountMapper = mailAccountMapper;
    }

    private final Map<String, Slot> slots = new ConcurrentHashMap<String, Slot>();

    /**
     * 접속해서 작업을 실행한다. 작업이 연 폴더는 작업에서 닫아야 한다.
     */
    public <T> T run(MailAccountVO account, Work<T> work) throws MessagingException, IOException {
        Slot slot = slots.computeIfAbsent(account.getEmino(), k -> new Slot());
        try {
            if (!slot.permits.tryAcquire(30, TimeUnit.SECONDS)) {
                throw new MessagingException("too many requests: emino=" + account.getEmino());
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new MessagingException("interrupted", ex);
        }
        try {
            // 서버나 비밀번호를 바꾸면 이전 접속을 사용하지 않는다
            String key = String.join("|", account.getEmiimap(), Objects.toString(account.getEmiimapport()), account.getEmiuser(), account.getEmipw());
            IMAPStore store = take(slot, key);
            if (store == null) {
                store = connect(account);
            }
            boolean ok = false;
            try {
                T ret = work.run(store);
                ok = true;
                return ret;
            } finally {
                if (ok) {
                    synchronized (slot.idle) {
                        slot.idle.push(new Conn(store, key, System.currentTimeMillis()));
                    }
                } else {
                    close(store);
                }
            }
        } finally {
            slot.permits.release();
        }
    }

    private IMAPStore take(Slot slot, String key) {
        for (;;) {
            Conn conn;
            synchronized (slot.idle) {
                conn = slot.idle.poll();
            }
            if (conn == null) {
                return null;
            }
            // isConnected는 메일 서버에 NOOP을 보내서 확인한다
            if (conn.key.equals(key) && (System.currentTimeMillis() - conn.used < CHECK || conn.store.isConnected())) {
                return conn.store;
            }
            close(conn.store);
        }
    }

    /**
     * 저장된 계정으로 접속. 로그인에 실패한 계정은 표시해 두고, 계정이 잠기지 않도록 자동 확인(MailWatcher)에서 제외한다.
     */
    IMAPStore connect(MailAccountVO account) throws MessagingException {
        try {
            IMAPStore store = connect(account, CryptoUtil.decrypt(account.getEmipw()));
            if ("Y".equals(account.getEmierror())) {
                mailAccountMapper.updateMailError(Map.of("emino", account.getEmino(), "emierror", "N"));
            }
            return store;
        } catch (AuthenticationFailedException ex) {
            mailAccountMapper.updateMailError(Map.of("emino", account.getEmino(), "emierror", "Y"));
            throw ex;
        }
    }

    /**
     * 접속. 143 포트는 STARTTLS, 나머지는 SSL. 암호화하지 않은 접속은 하지 않는다. 포트가 올바르지 않으면 993.
     */
    static IMAPStore connect(MailAccountVO account, String password) throws MessagingException {
        String port = Objects.toString(account.getEmiimapport(), "").trim();
        if (!port.matches("\\d{1,5}")) {
            port = "993";
        }
        Properties props = new Properties();
        if ("143".equals(port)) {
            props.put("mail.imap.starttls.enable", "true");
            props.put("mail.imap.starttls.required", "true");
        } else {
            props.put("mail.imap.ssl.enable", "true");
        }
        props.put("mail.imap.ssl.checkserveridentity", "true");
        props.put("mail.imap.connectiontimeout", "10000");
        props.put("mail.imap.timeout", "60000");
        props.put("mail.imap.writetimeout", "60000");
        props.put("mail.imap.fetchsize", String.valueOf(1024 * 1024));      // 원문을 나눠 받는 크기

        IMAPStore store = (IMAPStore) Session.getInstance(props).getStore("imap");
        store.connect(account.getEmiimap(), Integer.parseInt(port), account.getEmiuser(), password);
        return store;
    }

    static void close(IMAPStore store) {
        try {
            store.close();
        } catch (MessagingException ex) {
            LOGGER.debug("close: {}", ex.getMessage());
        }
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void closeIdle() {
        closeOlder(System.currentTimeMillis() - IDLE);
    }

    private void closeOlder(long time) {
        for (Slot slot : slots.values()) {
            for (;;) {
                Conn conn;
                synchronized (slot.idle) {
                    conn = slot.idle.peekLast();        // 가장 오래 쉰 접속
                    if (conn == null || conn.used > time) {
                        break;
                    }
                    slot.idle.pollLast();
                }
                close(conn.store);
            }
        }
    }

    @Override
    public void destroy() {
        closeOlder(Long.MAX_VALUE);
    }
}
