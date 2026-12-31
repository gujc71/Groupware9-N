package gu.common;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.util.HtmlUtils;

public class CommonUtil {
    static final Logger LOGGER = LoggerFactory.getLogger(CommonUtil.class);
    /** 생성 비용이 크고 스레드에 안전하므로 하나를 함께 사용한다. */
    public static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * JSON (String)을 문자열로 변환하여 클라이언트에 전송.
     * AJax 용. 
     */
    public static void writeJson(HttpServletResponse response, Object value) {
        response.setContentType("application/json;charset=UTF-8");
        
        try {
            response.getWriter().print( MAPPER.writeValueAsString(value));
        } catch (IOException | JacksonException ex) {
            LOGGER.error("writeJson", ex);
        }        
    }
    
    /**
     * 글자를 HTML로 변환. 태그가 실행되지 않도록 이스케이프한다.
     */
    public static String textToHtml(String txt) {
        if (txt == null) return "";
        return HtmlUtils.htmlEscape(txt, "UTF-8").replace(" ", "&nbsp;").replace("\n", "<br>");
    } 
}
