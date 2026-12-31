package gu.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import gu.messenger.MessengerHandler;
import gu.messenger.MessengerHandshake;

/**
 * 메신저 새 메시지 알림. 로그인 세션이 있어야 연결된다.
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    private final MessengerHandler messengerHandler;

    public WebSocketConfig(MessengerHandler messengerHandler) {
        this.messengerHandler = messengerHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(messengerHandler, "/messengerWs").addInterceptors(new MessengerHandshake());
    }

    /**
     * 예약 작업(@Scheduled): 메신저 예약 발송, 새 메일 확인, 일정과 업무 알림.
     * WebSocket을 쓰면 Boot가 스케줄러를 만들지 않으므로 직접 만든다.
     */
    @Bean
    public ThreadPoolTaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler ret = new ThreadPoolTaskScheduler();
        ret.setPoolSize(5);
        ret.setThreadNamePrefix("taskScheduler-");
        return ret;
    }
}
