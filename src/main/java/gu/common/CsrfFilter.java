package gu.common;

import java.io.IOException;
import java.net.URI;
import java.util.regex.Pattern;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 다른 사이트에서 로그인한 사용자의 권한으로 요청을 보내는 것(CSRF)을 막는다.
 * - 자료를 바꾸는 주소(이름이 Save, Delete 등으로 끝난다)는 POST만 허용한다. 새 주소를 만들 때도 이 이름 규칙을 따른다.
 * - POST는 브라우저가 보내는 Sec-Fetch-Site, Origin, Referer로 같은 사이트의 요청인지 확인한다.
 * 프록시를 사용하면 원래 Host를 전달해야 한다. (nginx: proxy_set_header Host $http_host)
 */
public class CsrfFilter extends OncePerRequestFilter {
    private static final Logger LOGGER = LoggerFactory.getLogger(CsrfFilter.class);
    private static final Pattern CHANGE = Pattern.compile("(Save|Delete|DeleteAll|Approve|Cancel|Batch|Move|Switch|Import|Send|Upload|Process|Restore)$");

    /**
     * 자료를 바꾸는 주소인지 여부.
     */
    public static boolean isChange(String path) {
        return CHANGE.matcher(path).find();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws IOException, ServletException {
        if (request.getMethod().matches("GET|HEAD|OPTIONS")) {
            if (isChange(request.getServletPath())) {
                response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
                return;
            }
        } else if (!isSameSite(request)) {
            LOGGER.warn("CSRF blocked: {} origin={} referer={} host={}", request.getServletPath(), request.getHeader("Origin"),
                    request.getHeader("Referer"), request.getHeader("Host"));
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean isSameSite(HttpServletRequest request) {
        String site = request.getHeader("Sec-Fetch-Site");
        if (site != null) {         // https와 localhost에서만 보낸다
            return "same-origin".equals(site) || "none".equals(site);
        }
        String source = request.getHeader("Origin");
        if (source == null) {
            source = request.getHeader("Referer");
        }
        if (source == null) {
            return false;
        }
        try {
            String authority = URI.create(source).getAuthority();
            return authority != null && authority.equalsIgnoreCase(request.getHeader("Host"));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
