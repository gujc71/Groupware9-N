package gu.sign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 전자결재 양식의 입력항목 정의.
 */
class SignFieldsTest {

    @Test
    @DisplayName("정의가 없으면 빈 목록, JSON이 아니면 안내한다")
    void parse() {
        assertTrue(SignFields.parse(null).isEmpty());
        assertTrue(SignFields.parse("").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> SignFields.parse("{잘못된 값"));
    }

    @Test
    @DisplayName("저장한 정의를 다시 확인해도 같다")
    void check() {
        String saved = SignFields.check("[{\"id\":\"a1\",\"label\":\" 사유 \",\"type\":\"text\",\"width\":\"H\"}]");
        assertEquals("사유", SignFields.parse(saved).get(0).getLabel());
        assertEquals(saved, SignFields.check(saved));
    }

    @Test
    @DisplayName("이름이 없거나, 번호가 겹치거나, 모르는 종류면 저장하지 않는다")
    void invalid() {
        assertThrows(IllegalArgumentException.class, () -> SignFields.check("[{\"id\":\"a1\",\"label\":\"\",\"type\":\"text\"}]"));
        assertThrows(IllegalArgumentException.class, () -> SignFields.check("[{\"id\":\"a1\",\"label\":\"가\",\"type\":\"text\"},{\"id\":\"a1\",\"label\":\"나\",\"type\":\"text\"}]"));
        assertThrows(IllegalArgumentException.class, () -> SignFields.check("[{\"id\":\"a1\",\"label\":\"가\",\"type\":\"script\"}]"));
    }

    @Test
    @DisplayName("작성하는 동안 양식이 바뀌면 버전이 달라진다")
    void version() {
        assertEquals(SignFields.version(null), SignFields.version("[]"));
        assertTrue(!SignFields.version("[]").equals(SignFields.version("[{}]")));
    }
}
