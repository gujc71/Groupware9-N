package gu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import gu.common.CsrfFilter;

/**
 * 빈 DB에 테이블을 만들고(Flyway) 전체를 실행한다. 자료를 지우므로 테스트용 DB를 TEST_DB_URL로 지정했을 때만 실행한다.
 */
@SpringBootTest(properties = {"db.url=${TEST_DB_URL}", "db.username=${TEST_DB_USERNAME}", "db.password=${TEST_DB_PASSWORD}", "db.migrate=true",
        "spring.datasource.url=${TEST_DB_URL}", "spring.datasource.username=${TEST_DB_USERNAME}", "spring.datasource.password=${TEST_DB_PASSWORD}"})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = "jdbc:mariadb:.+test.*")
class ApplicationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private RequestMappingHandlerMapping requestMappingHandlerMapping;

    /** 최초 관리자는 비밀번호를 바꾸기 전에는 다른 화면을 열 수 없다 */
    @BeforeEach
    void setUp() {
        jdbc.update("UPDATE COM_USER SET PWCHANGE='N', USERROLE='A', ADMINPERM=NULL WHERE USERNO=1");
    }

    private static MockHttpSession admin() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userno", "1");
        session.setAttribute("userid", "admin");
        session.setAttribute("usernm", "관리자");
        session.setAttribute("userrole", "A");
        return session;
    }

    @Test
    @DisplayName("자료를 바꾸는 주소는 모두 POST이고, 메서드를 정하지 않은 주소가 없다")
    void changeByPost() {
        requestMappingHandlerMapping.getHandlerMethods().keySet().forEach(info -> {
            assertEquals(1, info.getMethodsCondition().getMethods().size(), "메서드를 하나만 지정하세요: " + info);
            boolean post = info.getMethodsCondition().getMethods().contains(RequestMethod.POST);
            List<String> gets = info.getPatternValues().stream().filter(url -> !post && CsrfFilter.isChange(url)).toList();
            assertTrue(gets.isEmpty(), "CsrfFilter가 막는 이름입니다. POST로 바꾸세요: " + gets);
        });
    }

    @Test
    @DisplayName("로그인하지 않으면 로그인 화면으로 보내고, Ajax는 401을 보낸다")
    void login() throws Exception {
        mvc.perform(get("/boardList")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/memberLogin"));
        mvc.perform(get("/boardList").header("X-Requested-With", "XMLHttpRequest")).andExpect(status().isUnauthorized());
        mvc.perform(get("/memberLogin")).andExpect(status().isOk()).andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    @DisplayName("관리 화면: 권한을 받은 메뉴만 열 수 있고, 권한을 바꾸면 다시 로그인하지 않아도 바로 적용된다")
    void adminPermission() throws Exception {
        MockHttpSession session = admin();
        mvc.perform(get("/adminSecurity").session(session)).andExpect(status().isOk());
        jdbc.update("UPDATE COM_USER SET USERROLE='U', ADMINPERM='B' WHERE USERNO=1");
        mvc.perform(get("/adminBoardGroupList").session(session)).andExpect(status().isOk());
        mvc.perform(get("/adminUser").session(session)).andExpect(redirectedUrl("/noAuthMessage"));
        mvc.perform(get("/adminSecurity").session(session)).andExpect(redirectedUrl("/noAuthMessage"));
    }

    @Test
    @DisplayName("임시 비밀번호로 로그인하면 비밀번호부터 바꾼다")
    void passwordChange() throws Exception {
        jdbc.update("UPDATE COM_USER SET PWCHANGE='Y' WHERE USERNO=1");
        mvc.perform(get("/boardList").session(admin())).andExpect(redirectedUrl("passwordChange"));
    }

    @Test
    @DisplayName("다른 사이트에서 보낸 요청은 막는다")
    void csrf() throws Exception {
        mvc.perform(post("/boardSave").header("Origin", "https://evil.example").header("Host", "localhost")).andExpect(status().isForbidden());
        mvc.perform(get("/boardSave").servletPath("/boardSave")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    @DisplayName("입력을 확인해서 안내한다")
    void validation() throws Exception {
        mvc.perform(post("/contactSave").session(admin()).header("Sec-Fetch-Site", "same-origin").header("X-Requested-With", "XMLHttpRequest").param("acname", " "))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("이름을 입력해 주세요."));
    }

    @Test
    @DisplayName("문자열도 JSON으로 보낸다")
    void json() throws Exception {
        mvc.perform(get("/sessionCheck").session(admin())).andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(content().string("\"OK\""));
    }

    @Test
    @DisplayName("모든 테이블의 콜레이션이 같다")
    void collation() {
        assertEquals(List.of(), jdbc.queryForList("SELECT CONCAT(TABLE_NAME, '.', COLUMN_NAME) FROM information_schema.COLUMNS"
                + " WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME<>'flyway_schema_history' AND COLLATION_NAME<>'utf8mb4_general_ci'", String.class));
    }

    @Test
    @DisplayName("데모 데이터를 만든다")
    void demo() throws Exception {
        mvc.perform(post("/adminDemoSave").session(admin()).header("Sec-Fetch-Site", "same-origin").header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isOk());
        assertEquals(20, jdbc.queryForObject("SELECT COUNT(*) FROM COM_USER WHERE USERID LIKE 'demo%'", Integer.class));
    }
}
