package gu.config;

import java.util.Map;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer.FrameOptionsConfig;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.header.HeaderWriterFilter;

import gu.common.CsrfFilter;
import gu.member.LoginFilter;
import gu.member.MemberSvc;

/**
 * 로그인과 관리자 권한, 보안 헤더. 여기에 없는 주소는 모두 로그인해야 한다.
 * 로그인 과정(2단계 인증, 승인 대기, 실패 제한)은 LoginCtr가 처리하고 사용자를 세션에 저장한다. LoginFilter가 요청마다 세션의 사용자를 확인한다.
 */
@Configuration
public class SecurityConfig {
    /** 정적 파일 */
    static final String[] STATIC = {"/js/**", "/css/**", "/images/**"};
    /** 로그인하지 않아도 여는 주소. messengerWs는 MessengerHandshake가 확인한다 */
    static final String[] PUBLIC = {"/memberLogin", "/memberLoginProcess", "/loginOtp", "/loginOtpProcess", "/accountStatus", "/calendarFeed",
            "/siteImage", "/sw.js", "/manifest.json", "/messengerWs"};
    // 관리자가 아니어도 권한(COM_USER.ADMINPERM)을 받으면 사용할 수 있는 화면. 여기에 없는 관리 화면(ad로 시작)은 관리자만 사용한다.
    // 통계는 근태와 자원 예약만 담당자에게 보여준다. 전자결재 통계에는 문서 제목과 지출 금액이 있으므로 관리자만 본다.
    private static final Map<String, String> PERMS = Map.ofEntries(Map.entry("/adminBoardGroup*", "B"), Map.entry("/adminDept*", "O"), Map.entry("/adminUser*", "O"),
            Map.entry("/adminSignDocType*", "S"), Map.entry("/adminSignField*", "S"), Map.entry("/adminLeave*", "T"), Map.entry("/adminAttend*", "T"),
            Map.entry("/adminResource*", "R"), Map.entry("/adminHoliday*", "R"), Map.entry("/adminStatAttend*", "T"), Map.entry("/adminStatReserve*", "R"));

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, MemberSvc memberSvc) throws Exception {
        http.authorizeHttpRequests(auth -> {
            auth.dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.INCLUDE, DispatcherType.ERROR).permitAll();     // JSP와 오류 화면
            auth.requestMatchers(STATIC).permitAll().requestMatchers(PUBLIC).permitAll();
            PERMS.forEach((url, perm) -> auth.requestMatchers(url).hasAnyAuthority("ROLE_A", "PERM_" + perm));
            auth.requestMatchers("/ad*").hasAuthority("ROLE_A").anyRequest().authenticated();
        });
        http.addFilterBefore(new LoginFilter(memberSvc, STATIC, PUBLIC), AuthorizationFilter.class);
        http.exceptionHandling(ex -> ex.authenticationEntryPoint((req, res, e) -> {
            // Ajax는 로그인 화면이 결과로 전달되지 않도록 401로 알린다. (groupware.js에서 안내)
            if ("XMLHttpRequest".equals(req.getHeader("X-Requested-With"))) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            } else {
                res.sendRedirect(req.getContextPath() + "/memberLogin");
            }
        }).accessDeniedHandler((req, res, e) -> res.sendRedirect(req.getContextPath() + "/noAuthMessage")));

        // 다른 사이트에서 보낸 요청은 토큰 대신 브라우저가 보내는 헤더로 막는다
        http.csrf(AbstractHttpConfigurer::disable).addFilterAfter(new CsrfFilter(), HeaderWriterFilter.class)
                .addFilterBefore(new CspFilter(), HeaderWriterFilter.class);
        // 캐시는 WebConfig와 컨트롤러에서 정한다. HSTS는 https를 처리하는 웹 서버(프록시)에서 설정한다.
        http.headers(headers -> headers.cacheControl(cache -> cache.disable()).httpStrictTransportSecurity(hsts -> hsts.disable())
                .frameOptions(FrameOptionsConfig::sameOrigin));

        // 로그인 정보는 LoginCtr가 세션에 저장하므로 스프링 시큐리티는 세션을 쓰지 않는다
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityContext(context -> context.securityContextRepository(new RequestAttributeSecurityContextRepository()))
                .requestCache(AbstractHttpConfigurer::disable).logout(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable).httpBasic(AbstractHttpConfigurer::disable);
        return http.build();
    }
}
