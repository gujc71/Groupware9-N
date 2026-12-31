package gu.config;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 이 사이트의 JS 파일과, 요청마다 새로 만드는 번호(nonce)를 붙인 스크립트만 실행하게 한다. JSP에서는 &lt;script nonce="${cspNonce}"&gt;로 쓴다.
 * onclick 같은 속성과 javascript: 주소는 실행되지 않는다. data-onclick을 쓴다. (groupware.js)
 */
class CspFilter extends OncePerRequestFilter {
    // 별창과 본문을 iframe으로 표시하므로 같은 사이트의 iframe은 허용한다. 외부 스크립트를 쓰려면 script-src에 추가해야 한다.
    // 이미지는 게시물과 메일 본문의 외부 그림 때문에 제한하지 않는다. 더 엄격하게 할 화면은 컨트롤러에서 헤더를 다시 지정한다. (SignCtr)
    private static final String CSP = "script-src 'self' 'nonce-%s'; object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'self'";

    private final SecureRandom random = new SecureRandom();

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
        // Ajax로 받은 화면은 이미 열린 문서에서 실행하므로 그 문서의 번호를 쓴다. 다른 사이트는 이 헤더를 보낼 수 없다.
        String nonce = req.getHeader("X-Nonce");
        if (nonce == null || !nonce.matches("[\\w-]{22}")) {
            byte[] bytes = new byte[16];
            random.nextBytes(bytes);
            nonce = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        }
        req.setAttribute("cspNonce", nonce);
        res.setHeader("Content-Security-Policy", CSP.formatted(nonce));
        chain.doFilter(req, res);
    }
}
