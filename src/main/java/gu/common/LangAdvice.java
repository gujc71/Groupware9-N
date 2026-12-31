package gu.common;

import java.util.HashMap;
import java.util.Map;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * Ajax로 보내는 안내를 사용자의 언어로 바꾼다: 문자열 결과와 message, error의 글
 */
@ControllerAdvice
public class LangAdvice implements ResponseBodyAdvice<Object> {
    private static final String[] NAMES = {"message", "error"};

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType contentType, Class<? extends HttpMessageConverter<?>> converterType,
            ServerHttpRequest request, ServerHttpResponse response) {
        if (body instanceof String text) {
            return Lang.translate(text);
        }
        if (body instanceof Map<?, ?> map) {
            for (String name : NAMES) {
                if (map.get(name) instanceof String text && !text.equals(Lang.translate(text))) {
                    Map<Object, Object> ret = new HashMap<Object, Object>(map);
                    ret.put(name, Lang.translate(text));
                    return ret;
                }
            }
        }
        return body;
    }
}
