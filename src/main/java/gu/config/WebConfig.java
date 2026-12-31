package gu.config;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;

import jakarta.servlet.ServletException;
import jakarta.servlet.SessionTrackingMode;

import org.springframework.boot.web.error.ErrorPage;
import org.springframework.boot.web.error.ErrorPageRegistrar;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

import gu.common.AdminInterceptor;
import gu.common.Lang;
import gu.common.LoginInterceptor;
import gu.common.UiInterceptor;

/**
 * 인터셉터, 정적 파일, 언어, 세션, 오류 화면.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final LoginInterceptor loginInterceptor;
    private final UiInterceptor uiInterceptor;
    private final AdminInterceptor adminInterceptor;

    public WebConfig(LoginInterceptor loginInterceptor, UiInterceptor uiInterceptor, AdminInterceptor adminInterceptor) {
        this.loginInterceptor = loginInterceptor;
        this.uiInterceptor = uiInterceptor;
        this.adminInterceptor = adminInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        LocaleChangeInterceptor locale = new LocaleChangeInterceptor();     // 언어 변경: ?lang=en
        locale.setParamName("lang");
        locale.setIgnoreInvalidLocale(true);
        registry.addInterceptor(locale);
        registry.addInterceptor(loginInterceptor).addPathPatterns("/**").excludePathPatterns(SecurityConfig.PUBLIC).excludePathPatterns(SecurityConfig.STATIC);
        registry.addInterceptor(uiInterceptor).addPathPatterns("/**").excludePathPatterns(SecurityConfig.STATIC);      // 화면 설정과 끈 메뉴 차단
        registry.addInterceptor(adminInterceptor).addPathPatterns("/ad*");
    }

    /**
     * 컨트롤러가 "OK" 같은 문자열을 반환해도 JSON으로 보낸다. 화면의 스크립트는 JSON으로 읽는다. (groupware.js의 fn_ajax)
     */
    @Override
    public void configureMessageConverters(HttpMessageConverters.ServerBuilder builder) {
        builder.configureMessageConvertersList(list -> list.removeIf(StringHttpMessageConverter.class::isInstance));
    }

    /**
     * 라이브러리는 바뀌지 않으므로 30일 동안 캐시한다. JSP에서는 ${asset['경로']}로 써야 내용이 바뀔 때 주소도 바뀐다. 나머지는 매번 변경 여부를 확인한다.
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        CacheControl library = CacheControl.maxAge(Duration.ofDays(30)).cachePublic();
        registry.addResourceHandler("/js/*.min.js").addResourceLocations("/js/").setCacheControl(library);
        // JS가 고정된 주소로 불러오는 라이브러리는 매번 확인한다 (mailWorker.js)
        registry.addResourceHandler("/js/postal-mime.min.js").addResourceLocations("/js/").setCacheControl(CacheControl.noCache());
        registry.addResourceHandler("/css/fontawesome/**").addResourceLocations("/css/fontawesome/").setCacheControl(library);
        registry.addResourceHandler("/css/sb-admin/*.min.*").addResourceLocations("/css/sb-admin/").setCacheControl(library);
        registry.addResourceHandler("/js/**").addResourceLocations("/js/").setCacheControl(CacheControl.noCache());
        registry.addResourceHandler("/css/**").addResourceLocations("/css/").setCacheControl(CacheControl.noCache());
        registry.addResourceHandler("/images/**").addResourceLocations("/images/");
    }

    /**
     * 선택한 언어를 쿠키에 보관한다.
     */
    @Bean
    public LocaleResolver localeResolver() {
        CookieLocaleResolver ret = new CookieLocaleResolver("lang");
        ret.setDefaultLocale(Locale.KOREAN);
        ret.setCookieMaxAge(Duration.ofDays(365));
        return ret;
    }

    /**
     * JSP에서 쓰는 asset, t(Lang)와 세션 설정. 톰캣에 배포할 때도 적용되도록 application.properties(server.servlet.session)가 아니라 여기에서 설정한다.
     */
    @Bean
    public ServletContextInitializer contextConfig() {
        return context -> {
            context.setAttribute("asset", new AssetMap(context));
            context.setAttribute("t", new Lang());
            try (InputStream file = context.getResourceAsStream("/js/lang_en.js")) {
                Lang.load(file);
            } catch (IOException ex) {
                throw new ServletException(ex);
            }
            context.setSessionTimeout(30);
            context.setSessionTrackingModes(Set.of(SessionTrackingMode.COOKIE));
            context.getSessionCookieConfig().setHttpOnly(true);
        };
    }

    @Bean
    public ErrorPageRegistrar errorPages() {
        return registry -> registry.addErrorPages(new ErrorPage(Exception.class, "/WEB-INF/jsp/common/error.jsp"),
                new ErrorPage(HttpStatus.NOT_FOUND, "/WEB-INF/jsp/common/error404.jsp"),
                new ErrorPage(HttpStatus.INTERNAL_SERVER_ERROR, "/WEB-INF/jsp/common/error500.jsp"));
    }
}
