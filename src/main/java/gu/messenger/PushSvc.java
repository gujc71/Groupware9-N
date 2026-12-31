package gu.messenger;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import jakarta.annotation.PreDestroy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import gu.common.CommonUtil;
import gu.common.CryptoUtil;
import gu.common.Field3VO;
import gu.common.UserError;

/**
 * 웹 푸시: 화면을 닫았거나 다른 창을 보고 있을 때 기기에 알린다. https에서만 등록할 수 있다.
 * 서버 키는 처음 사용할 때 만들어 COM_CONFIG(push.key)에 저장한다. 개인키는 암호화한다. (CryptoUtil)
 */
@Service
public class PushSvc {
    private static final Logger LOGGER = LoggerFactory.getLogger(PushSvc.class);
    // 서버가 다른 주소로 요청하지 않도록 브라우저의 푸시 서비스만 허용한다
    private static final Pattern HOST = Pattern.compile("^(fcm\\.googleapis\\.com|updates\\.push\\.services\\.mozilla\\.com|[\\w.-]+\\.notify\\.windows\\.com|([\\w-]+\\.)?push\\.apple\\.com)$");
    private static final String KEY = "push.key";

    private final MessengerMapper messengerMapper;
    private final MessengerHandler messengerHandler;

    public PushSvc(MessengerMapper messengerMapper, MessengerHandler messengerHandler) {
        this.messengerMapper = messengerMapper;
        this.messengerHandler = messengerHandler;
    }

    private final ThreadPoolExecutor pool = new ThreadPoolExecutor(2, 2, 60, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>(1000), r -> {
        Thread thread = new Thread(r, "web-push");
        thread.setDaemon(true);
        return thread;
    });
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();
    private volatile String[] keys;

    @PreDestroy
    public void destroy() {
        pool.shutdownNow();
    }

    /**
     * 서버 키: {공개키, 개인키}. 서버 여러 대가 함께 시작해도 먼저 저장한 키를 사용한다.
     */
    private synchronized String[] getKeys() {
        if (keys == null) {
            try {
                String saved = messengerMapper.selectConfigOne(KEY);
                if (saved == null) {
                    String[] made = WebPush.newKeys();
                    messengerMapper.insertConfigOnce(new Field3VO(KEY, made[0] + "|" + CryptoUtil.encrypt(made[1]), null));
                    saved = messengerMapper.selectConfigOne(KEY);
                }
                String[] parts = saved.split("\\|", 2);
                keys = new String[] {parts[0], CryptoUtil.decrypt(parts[1])};
            } catch (GeneralSecurityException ex) {
                throw new IllegalStateException("push key", ex);
            }
        }
        return keys;
    }

    public String getPublicKey() {
        return getKeys()[0];
    }

    /**
     * 기기 등록. 주소의 해시를 반환한다. 다른 사람이 쓰던 브라우저면 지금 로그인한 사람으로 바꾼다.
     */
    public String insertSub(PushSubVO param) {
        try {
            URI uri = URI.create(param.getPsurl());
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null || !HOST.matcher(uri.getHost()).matches() || uri.getPort() != -1 || param.getPsurl().length() > 1000) {
                throw new UserError("지원하지 않는 브라우저입니다.");
            }
            WebPush.toPublicKey(WebPush.DEC.decode(param.getPskey()));
            if (WebPush.DEC.decode(param.getPsauth()).length != 16) {
                throw new UserError("알림을 등록하지 못했습니다.");
            }
            param.setPshash(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(param.getPsurl().getBytes(StandardCharsets.UTF_8))));
        } catch (UserError ex) {
            throw ex;
        } catch (GeneralSecurityException | RuntimeException ex) {
            throw new UserError("알림을 등록하지 못했습니다.");
        }
        messengerMapper.savePushSub(param);
        messengerMapper.deletePushSubOld(param.getUserno());
        return param.getPshash();
    }

    public void deleteSub(String pshash, String userno) {
        messengerMapper.deletePushSubMine(new Field3VO(pshash, userno, null));
    }

    /**
     * 화면을 보고 있지 않은 사용자의 기기에 보낸다. 요청을 기다리게 하지 않도록 따로 처리한다.
     */
    public void send(Collection<String> usernos, String title, String body, String url, String tag) {
        List<String> users = usernos.stream().filter(no -> !messengerHandler.isWatching(no)).toList();
        if (users.isEmpty()) {
            return;
        }
        try {
            pool.execute(() -> sendAll(users, title, body, url, tag));
        } catch (RejectedExecutionException ex) {
            LOGGER.warn("push queue is full");
        }
    }

    private void sendAll(List<String> users, String title, String body, String url, String tag) {
        try {
            List<PushSubVO> subs = messengerMapper.selectPushSub(users);
            if (subs.isEmpty()) {
                return;
            }
            String text = body.length() > 100 ? body.substring(0, 100) + "…" : body;
            byte[] data = CommonUtil.MAPPER.writeValueAsBytes(Map.of("title", title, "body", text, "url", url, "tag", tag));
            for (PushSubVO sub : subs) {
                send(sub, data);
            }
        } catch (DataAccessException | IllegalStateException ex) {
            LOGGER.error("push", ex);
        }
    }

    private void send(PushSubVO sub, byte[] data) {
        try {
            String contact = System.getenv("PUSH_CONTACT");
            HttpRequest request = HttpRequest.newBuilder(URI.create(sub.getPsurl())).timeout(Duration.ofSeconds(10))
                    .header("TTL", "86400").header("Urgency", "high").header("Content-Encoding", "aes128gcm").header("Content-Type", "application/octet-stream")
                    .header("Authorization", WebPush.authorization(sub.getPsurl(), getKeys()[0], getKeys()[1], contact == null ? "mailto:admin@example.com" : contact))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(WebPush.encrypt(data, sub.getPskey(), sub.getPsauth()))).build();
            int status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status == 404 || status == 410) {       // 브라우저에서 알림을 끈 기기
                messengerMapper.deletePushSub(sub.getPshash());
            } else if (status >= 300) {
                LOGGER.warn("push failed: {} {}", URI.create(sub.getPsurl()).getHost(), status);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (java.io.IOException | GeneralSecurityException | RuntimeException ex) {
            LOGGER.warn("push failed: {}", ex.toString());
        }
    }
}
