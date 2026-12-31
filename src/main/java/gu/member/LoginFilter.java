package gu.member;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 세션의 사용자를 스프링 시큐리티에 알린다. 권한: ROLE_역할(A 관리자), PERM_일부 관리 권한.
 * 로그인한 뒤에 비활성/삭제되거나 권한, 비밀번호가 바뀐 경우를 바로 반영하도록 요청마다 확인한다.
 */
public class LoginFilter extends OncePerRequestFilter {
    /** 확인한 사용자(UserVO)를 담은 요청 속성 */
    public static final String USER = "loginUser";

    private final MemberSvc memberSvc;
    private final List<RequestMatcher> skips;

    public LoginFilter(MemberSvc memberSvc, String[]... skips) {
        this.memberSvc = memberSvc;
        this.skips = Stream.of(skips).flatMap(Stream::of).<RequestMatcher>map(PathPatternRequestMatcher.withDefaults()::matcher).toList();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return skips.stream().anyMatch(skip -> skip.matches(request));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        Object userno = session == null ? null : session.getAttribute("userno");
        if (userno != null) {
            UserVO user = memberSvc.selectMemberForSession(userno.toString());
            if (user == null || !"A".equals(user.getUserstatus()) || !Objects.equals(user.getPwdate(), session.getAttribute("pwdate"))) {
                session.invalidate();
            } else {
                session.setAttribute("userrole", user.getUserrole());
                session.setAttribute("adminperm", user.getAdminperm());
                request.setAttribute(USER, user);
                login(user);
            }
        }
        chain.doFilter(request, response);
    }

    private static void login(UserVO user) {
        String perms = user.getAdminperm() == null ? "" : user.getAdminperm();
        List<SimpleGrantedAuthority> authorities = Stream.concat(Stream.of("ROLE_" + user.getUserrole()), perms.chars().filter(Character::isLetter).mapToObj(c -> "PERM_" + (char) c))
                .map(SimpleGrantedAuthority::new).toList();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user.getUserno(), null, authorities));
        SecurityContextHolder.setContext(context);
    }
}
