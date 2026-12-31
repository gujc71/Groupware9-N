package gu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.boot.webmvc.autoconfigure.error.ErrorMvcAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 톰캣에 war로 배포하거나 java -jar로 직접 실행한다. 설정은 application.properties와 gu.config에 있다.
 * 오류 화면은 WebConfig에서 지정하므로 Boot의 기본 오류 화면은 사용하지 않는다. 사용자는 LoginCtr가 확인하므로 시큐리티의 기본 계정도 만들지 않는다.
 */
@SpringBootApplication(exclude = {ErrorMvcAutoConfiguration.class, UserDetailsServiceAutoConfiguration.class})
@EnableScheduling
public class GroupwareApplication extends SpringBootServletInitializer {

    public static void main(String[] args) {
        SpringApplication.run(GroupwareApplication.class, args);
    }

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(GroupwareApplication.class);
    }
}
