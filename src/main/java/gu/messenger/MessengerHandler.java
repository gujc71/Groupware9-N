package gu.messenger;

import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.annotation.PreDestroy;
import jakarta.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.PongMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.adapter.standard.StandardWebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

import gu.common.CommonUtil;
import gu.common.Field3VO;
import gu.etc.EtcSvc;

/**
 * 새 메시지와 알림을 접속 중인 사용자에게 전달한다. 모든 화면에서 연결한다. (js/notify.js) 전송(저장)은 /messengerSend로 처리한다.
 * 접속 정보는 메모리에 둔다. 서버를 여러 대로 운영하면 환경변수 CLUSTER=Y로 다른 서버의 접속자에게도 DB를 거쳐 전달한다.
 */
@Component("messengerHandler")
public class MessengerHandler extends TextWebSocketHandler {
    static final Logger LOGGER = LoggerFactory.getLogger(MessengerHandler.class);
    private static final int MAX_QUEUE = 500;               // 받지 못하고 쌓인 메시지가 이보다 많으면 끊는다. 다시 연결하면 화면에서 새로 조회한다
    private static final int PONG_TIMEOUT = 90_000;
    private static final int GRACE = 20_000;                // 화면을 새로 고치는 동안
    private static final boolean CLUSTER = "Y".equals(System.getenv("CLUSTER"));
    private static final String NODEID = UUID.randomUUID().toString();

    /**
     * 연결 하나. 느린 연결이 다른 사람의 전송을 막지 않도록 각자의 대기열에서 순서대로 보낸다.
     */
    private static class Client {
        final WebSocketSession session;
        final String userno;
        final Queue<WebSocketMessage<?>> queue = new ConcurrentLinkedQueue<WebSocketMessage<?>>();
        final AtomicInteger size = new AtomicInteger();
        final AtomicBoolean running = new AtomicBoolean();
        volatile long pong = System.currentTimeMillis();
        volatile boolean idle;          // 한동안 입력이 없음
        volatile boolean hidden;        // 다른 창을 보고 있음
        volatile String pshash;         // 푸시를 등록한 브라우저

        Client(WebSocketSession session, String userno) {
            this.session = session;
            this.userno = userno;
        }
    }

    private final MessengerMapper messengerMapper;
    private final PresenceSvc presenceSvc;
    private final EtcSvc etcSvc;

    public MessengerHandler(MessengerMapper messengerMapper, @Lazy PresenceSvc presenceSvc, @Lazy EtcSvc etcSvc) {
        this.messengerMapper = messengerMapper;
        this.presenceSvc = presenceSvc;
        this.etcSvc = etcSvc;
    }

    // 사용자번호 -> 연결 목록(여러 창이나 기기에서 접속할 수 있다)
    private final Map<String, Map<String, Client>> clients = new ConcurrentHashMap<String, Map<String, Client>>();
    private final Map<String, Long> closed = new ConcurrentHashMap<String, Long>();       // 마지막으로 끊긴 시각
    private final ExecutorService pool = Executors.newFixedThreadPool(8, r -> {
        Thread thread = new Thread(r, "messenger-send");
        thread.setDaemon(true);
        return thread;
    });

    private final Map<String, Long> received = new HashMap<String, Long>();     // 다른 서버에서 받아서 처리한 번호
    private boolean polled;
    private volatile Map<String, String> remote = Map.of();                     // 다른 서버의 접속자 -> A, I

    @PreDestroy
    public void destroy() {
        pool.shutdownNow();
    }

    /* =============================================================== 연결 */

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        if (session instanceof StandardWebSocketSession standard) {
            standard.getNativeSession().getUserProperties().put("org.apache.tomcat.websocket.BLOCKING_SEND_TIMEOUT", 5000L);
        }
        Client client = new Client(session, getUserno(session));
        clients.compute(client.userno, (userno, list) -> {
            Map<String, Client> ret = list == null ? new ConcurrentHashMap<String, Client>() : list;
            ret.put(session.getId(), client);
            return ret;
        });
        enqueue(client, new TextMessage("{\"push\":\"hello\",\"userno\":\"" + client.userno + "\"}"));     // 다른 사용자로 다시 로그인했는지 화면에서 확인한다
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        if (remove(getUserno(session), session.getId())) {
            closed.put(getUserno(session), System.currentTimeMillis());
        }
    }

    private boolean remove(String userno, String id) {
        boolean[] ret = {false};
        clients.computeIfPresent(userno, (key, list) -> {
            ret[0] = list.remove(id) != null;
            return list.isEmpty() ? null : list;
        });
        return ret[0];
    }

    private String getUserno(WebSocketSession session) {
        return session.getAttributes().get("userno").toString();
    }

    /**
     * 로그아웃하거나 로그인이 만료된 뒤에는 보내지 않는다.
     */
    private boolean isLogin(Client client) {
        try {
            return client.userno.equals(((HttpSession) client.session.getAttributes().get("session")).getAttribute("userno"));
        } catch (IllegalStateException ex) {     // 끝난 세션
            return false;
        }
    }

    /**
     * 비밀번호를 바꾼 사용자의 연결을 모두 끊는다. 로그인이 유지되는 화면은 확인한 뒤 바로 다시 연결한다. (notify.js)
     */
    public void closeUser(String userno) {
        clients.getOrDefault(userno, Map.of()).values().forEach(client -> close(client, CloseStatus.POLICY_VIOLATION));
    }

    /**
     * 목록에서만 빼면 화면은 연결된 것으로 알고 기다리므로 연결도 끊는다.
     */
    private void close(Client client, CloseStatus status) {
        remove(client.userno, client.session.getId());
        client.queue.clear();
        try {
            client.session.close(status);
        } catch (IOException | RuntimeException ex) {
            LOGGER.debug("close", ex);
        }
    }

    /**
     * 화면에서 보내는 내용. 로그인 시간을 늘리지 않으므로 자동으로 반복하는 것은 HTTP 대신 이것을 사용한다.
     * state: 화면의 상태(연결 확인을 겸한다), status: 다른 사용자의 접속 상태 조회, badge: 다시 연결했을 때 메뉴의 숫자 조회
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        Client client = clients.getOrDefault(getUserno(session), Map.of()).get(session.getId());
        if (client == null) {
            return;
        }
        client.pong = System.currentTimeMillis();
        if (!isLogin(client)) {
            close(client, CloseStatus.POLICY_VIOLATION);
            return;
        }
        try {
            JsonNode json = CommonUtil.MAPPER.readTree(message.getPayload());
            String type = json.path("type").asString("");
            if ("state".equals(type)) {
                client.idle = json.path("idle").asBoolean(false);
                client.hidden = json.path("hidden").asBoolean(false);
                String pshash = json.path("pshash").asString("");
                client.pshash = pshash.isEmpty() ? null : pshash;
                enqueue(client, new TextMessage("{\"push\":\"pong\"}"));
            } else if ("status".equals(type)) {
                List<String> users = json.path("users").valueStream().map(JsonNode::asString).filter(no -> no.matches("\\d{1,9}")).distinct().limit(500).toList();
                enqueue(client, new TextMessage(CommonUtil.MAPPER.writeValueAsString(Map.of("push", "status", "users", presenceSvc.selectStatus(users)))));
            } else if ("badge".equals(type)) {
                sendBadge(client.userno);
            }
        } catch (JacksonException ex) {
            LOGGER.debug("messenger receive", ex);
        }
    }

    /**
     * 안 읽은 메시지와 알림의 수를 이 사용자의 모든 화면에 보낸다.
     */
    public void sendBadge(String userno) {
        send(List.of(userno), Map.of("push", "badge", "msgCount", etcSvc.selectUnreadCount(userno), "alertCount", etcSvc.selectAlertCount(userno)));
    }

    @Override
    protected void handlePongMessage(WebSocketSession session, PongMessage message) {
        Client client = clients.getOrDefault(getUserno(session), Map.of()).get(session.getId());
        if (client != null) {
            client.pong = System.currentTimeMillis();
        }
    }

    /**
     * 프록시가 쉬는 연결을 끊지 않도록 ping을 보내고, 응답이 없는 연결과 로그인이 끝난 연결을 정리한다.
     */
    @Scheduled(fixedDelay = 30_000)
    public void checkClients() {
        long now = System.currentTimeMillis();
        clients.values().forEach(list -> list.values().forEach(client -> {
            if (!isLogin(client)) {
                close(client, CloseStatus.POLICY_VIOLATION);
            } else if (now - client.pong > PONG_TIMEOUT) {
                close(client, CloseStatus.SESSION_NOT_RELIABLE);
            } else {
                enqueue(client, new PingMessage());
            }
        }));
        closed.values().removeIf(time -> now - time > GRACE);
        if (CLUSTER) {
            syncOnline();
        }
    }

    /* =============================================================== 접속 상태 */

    /**
     * A: 사용 중, I: 자리 비움, null: 접속하지 않음
     */
    public String getState(String userno) {
        Collection<Client> list = clients.getOrDefault(userno, Map.of()).values();
        if (list.stream().anyMatch(c -> !c.idle)) {
            return "A";
        }
        String other = remote.get(userno);
        if (!list.isEmpty()) {
            return "A".equals(other) ? "A" : "I";
        }
        return other == null && System.currentTimeMillis() - closed.getOrDefault(userno, 0L) < GRACE ? "A" : other;
    }

    /**
     * 화면을 보고 있는지. 보고 있으면 푸시를 보내지 않는다.
     */
    public boolean isWatching(String userno) {
        return clients.getOrDefault(userno, Map.of()).values().stream().anyMatch(c -> !c.idle && !c.hidden) || "A".equals(remote.get(userno));
    }

    /* =============================================================== 전송 */

    /**
     * 지정한 사용자들에게 전송.
     */
    public void send(Collection<String> usernos, Object value) {
        if (usernos.isEmpty()) {
            return;
        }
        String json = CommonUtil.MAPPER.writeValueAsString(value);
        sendLocal(usernos, json);
        if (CLUSTER) {
            messengerMapper.insertPushQueue(new Field3VO(NODEID, String.join(",", usernos), json));
        }
    }

    private void sendLocal(Collection<String> usernos, String json) {
        TextMessage message = new TextMessage(json);
        for (String userno : usernos) {
            for (Client client : clients.getOrDefault(userno, Map.of()).values()) {
                if (isLogin(client)) {
                    enqueue(client, message);
                } else {
                    close(client, CloseStatus.POLICY_VIOLATION);
                }
            }
        }
    }

    private void enqueue(Client client, WebSocketMessage<?> message) {
        if (client.size.incrementAndGet() > MAX_QUEUE) {
            close(client, CloseStatus.SESSION_NOT_RELIABLE);
            return;
        }
        client.queue.add(message);
        if (!pool.isShutdown() && client.running.compareAndSet(false, true)) {
            pool.execute(() -> drain(client));
        }
    }

    private void drain(Client client) {
        do {
            WebSocketMessage<?> message;
            while ((message = client.queue.poll()) != null) {
                client.size.decrementAndGet();
                try {
                    client.session.sendMessage(message);
                } catch (IOException | RuntimeException ex) {
                    LOGGER.debug("messenger send failed", ex);
                    close(client, CloseStatus.SESSION_NOT_RELIABLE);
                }
            }
            client.running.set(false);
        } while (!client.queue.isEmpty() && client.running.compareAndSet(false, true));
    }

    /* =============================================================== 서버가 여러 대일 때 */

    private void syncOnline() {
        Map<String, String> users = new HashMap<String, String>();
        clients.forEach((userno, list) -> users.put(userno, list.values().stream().anyMatch(c -> !c.idle && !c.hidden) ? "A" : "I"));
        if (!users.isEmpty()) {
            messengerMapper.saveOnline(Map.of("nodeid", NODEID, "users", users));
        }
        messengerMapper.deleteOnline();
        messengerMapper.deletePushQueue();
        Map<String, String> ret = new HashMap<String, String>();
        messengerMapper.selectOnline(NODEID).forEach(row -> ret.put(row.getField1(), row.getField2()));
        remote = ret;
    }

    /**
     * 다른 서버에서 보낸 내용을 받는다. 번호 순서와 저장되는 순서가 다를 수 있어서 최근 20초를 조회하고 처리한 번호를 제외한다.
     */
    @Scheduled(fixedDelay = 1000)
    public void receiveQueue() {
        if (!CLUSTER) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Field3VO row : messengerMapper.selectPushQueue(NODEID)) {
            if (received.put(row.getField1(), now) == null && polled) {
                sendLocal(List.of(row.getField2().split(",")), row.getField3());
            }
        }
        polled = true;      // 시작하기 전에 보낸 것은 전달하지 않는다
        received.values().removeIf(time -> now - time > 60_000);
    }
}
