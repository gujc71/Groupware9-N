package gu.common;

import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.context.support.MessageSourceAccessor;
import org.springframework.stereotype.Component;

/**
 * 메시지 파일(message.properties)의 값을 스프링 빈이 아닌 곳에서도 읽는다.
 */
@Component
public class LocaleMessage {

    private static MessageSourceAccessor msAcc;
    
    public LocaleMessage(MessageSource messageSource) {
        msAcc = new MessageSourceAccessor(messageSource);
    }
    
    public static String getMessage(String key) {
        return msAcc.getMessage(key, Locale.getDefault());
    }
    
    public static String getMessage(String key, Object[] objs) {
        return msAcc.getMessage(key, objs, Locale.getDefault());
    }
}