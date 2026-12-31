package gu.common;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CommonTest {

    @Test
    @DisplayName("비밀번호: 8자 이상, 영문과 숫자, 아이디는 넣을 수 없다")
    void passwordRule() {
        assertNull(PasswordUtil.check("abcd1234", "hong"));
        assertNotNull(PasswordUtil.check("abc123", "hong"));
        assertNotNull(PasswordUtil.check("abcdefgh", "hong"));
        assertNotNull(PasswordUtil.check("12345678", "hong"));
        assertNotNull(PasswordUtil.check("Hong1234", "hong"));
        assertNotNull(PasswordUtil.check(null, "hong"));
        assertNotNull(PasswordUtil.check("가".repeat(30) + "a1", "hong"));       // bcrypt는 72바이트까지만 비교한다
    }

    @Test
    @DisplayName("다국어: 값이 들어간 문장을 찾고, 사용자가 쓴 글과 사전에 없는 글은 그대로 둔다")
    void lang() throws IOException {
        try (InputStream file = Files.newInputStream(Path.of("src/main/webapp/js/lang_en.js"))) {
            Lang.load(file);
        }
        assertEquals("Title: up to 255 characters.", Lang.translate("제목: 255자 이내로 입력해 주세요.", "en"));
        assertEquals("Stage: To do → Completed", Lang.translate("단계: 할 일 → 완료", "en"));
        assertTrue(Lang.translate("업무가 완료되었습니다: 검토", "en").endsWith(": 검토"));
        assertEquals("사용자가 쓴 글", Lang.translate("사용자가 쓴 글", "en"));
        assertEquals("단계: 할 일 → 완료", Lang.translate("단계: 할 일 → 완료", "ko"));
        assertEquals("단계", Lang.translate("단계"));       // 예약 작업에는 요청의 언어가 없다
        assertEquals("일", new Lang().get("요일|일"));
    }

    @Test
    void passwordHash() {
        String hash = PasswordUtil.hash("abcd1234");
        assertTrue(PasswordUtil.matches("abcd1234", hash));
        assertFalse(PasswordUtil.matches("abcd1235", hash));
        assertFalse(PasswordUtil.matches("abcd1234", null));
        assertFalse(PasswordUtil.matches(null, hash));
    }

    @Test
    @DisplayName("인증번호: RFC 6238의 예제와 같고, 한 번 쓴 번호는 다시 쓸 수 없다")
    void totp() {
        assertEquals("287082", TotpUtil.getCode("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", 59 / 30));
        String secret = TotpUtil.newSecret();
        long now = System.currentTimeMillis() / 30000;
        String code = TotpUtil.getCode(secret, now);
        long used = TotpUtil.verify(secret, code, 0);
        assertTrue(used > 0);
        assertFalse(TotpUtil.verify(secret, code, used) > 0);
    }

    @ParameterizedTest
    @DisplayName("자료를 바꾸는 주소는 GET으로 열 수 없다")
    @CsvSource({"/boardSave, true", "/boardReplyDelete, true", "/signDocCancel, true", "/adminDemoDeleteAll, true", "/boardList, false", "/scheduleRead, false"})
    void changeUrl(String path, boolean change) {
        assertEquals(change, CsrfFilter.isChange(path));
    }

    @Test
    @DisplayName("정해진 횟수를 넘으면 막고, 다른 사용자에게는 영향이 없다")
    void rateLimit() {
        RateLimiter limiter = new RateLimiter(2, 60);
        limiter.check("a");
        limiter.check("a");
        assertThrows(UserError.class, () -> limiter.check("a"));
        assertDoesNotThrow(() -> limiter.check("b"));
    }

    @Test
    @DisplayName("트리: 스크립트 안에 넣어도 끊기지 않고, 부모가 없는 노드는 표시하지 않는다")
    void tree() {
        String json = new TreeMaker().makeTreeByHierarchy(List.of(node("1", null, "</script>"), node("2", "1", "하위"), node("3", "99", "부모 없음")));
        assertFalse(json.contains("<"));
        assertTrue(json.contains("하위"));
        assertFalse(json.contains("부모 없음"));
    }

    private static TreeVO node(String key, String parent, String title) {
        TreeVO ret = new TreeVO();
        ret.setKey(key);
        ret.setParent(parent);
        ret.setTitle(title);
        return ret;
    }

    @ParameterizedTest
    @ValueSource(strings = {"<script>", "a & b", "\"'"})
    void html(String text) {
        assertFalse(CommonUtil.textToHtml(text).matches(".*[<>\"'].*"));
    }

    @Test
    @DisplayName("파일 이름은 겹치지 않는다")
    void newName() {
        assertEquals(1000, java.util.stream.Stream.generate(FileUtil::getNewName).limit(1000).filter(name -> name.matches("\\d{23}")).count());
    }
}
