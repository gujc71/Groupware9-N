package gu.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.security.crypto.bcrypt.BCrypt;

/**
 * 로그인 비밀번호의 해시와 규칙. bcrypt로 저장하고, 이전에 SHA-256으로 저장한 비밀번호는 로그인할 때 바꾼다.
 */
public class PasswordUtil {
    private static final int COST = 11;
    private static final int COST_DEMO = 4;
    private static final int MIN_LENGTH = 8;
    private static final int MAX_BYTES = 72;        // bcrypt의 한계
    private static final String TEMP_CHARS = "abcdefghjkmnpqrstuvwxyz23456789";   // 헷갈리는 글자(l, 1, i, o, 0)는 제외
    private static final SecureRandom RANDOM = new SecureRandom();
    // 없는 아이디로 로그인할 때도 같은 시간이 걸리도록 비교할 값
    private static final String DUMMY = BCrypt.hashpw("dummy", BCrypt.gensalt(COST));

    private PasswordUtil() {
    }

    public static String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(COST));
    }

    /**
     * 비밀번호가 공개되어 있는 데모 계정용. 여러 명을 한 번에 만들므로 빠르게 처리한다.
     */
    public static String hashDemo(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(COST_DEMO));
    }

    /**
     * 비밀번호 확인. hash가 null(없는 계정)이면 비교하는 시간만 쓰고 false.
     */
    public static boolean matches(String password, String hash) {
        if (password == null || password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return false;
        }
        if (hash == null) {
            BCrypt.checkpw(password, DUMMY);
            return false;
        }
        if (isOld(hash)) {
            return MessageDigest.isEqual(sha256(password).getBytes(StandardCharsets.UTF_8), hash.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
        }
        return BCrypt.checkpw(password, hash);
    }

    /**
     * 다시 저장해야 하는 이전 방식인지 여부.
     */
    public static boolean isOld(String hash) {
        return !hash.startsWith("$2");
    }

    /**
     * 비밀번호 규칙 확인. 사용할 수 없으면 이유, 있으면 null
     */
    public static String check(String password, String userid) {
        String pw = password == null ? "" : password;
        if (pw.length() < MIN_LENGTH || pw.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return "비밀번호는 " + MIN_LENGTH + "자 이상 " + MAX_BYTES + "자 이내로 입력해 주세요.";
        }
        if (!pw.matches(".*[A-Za-z].*") || !pw.matches(".*[0-9].*")) {
            return "비밀번호에는 영문자와 숫자가 모두 있어야 합니다.";
        }
        if (userid != null && userid.length() >= 3 && pw.toLowerCase(Locale.ROOT).contains(userid.toLowerCase(Locale.ROOT))) {
            return "비밀번호에 아이디를 넣을 수 없습니다.";
        }
        return null;
    }

    /**
     * 임시 비밀번호. 규칙에 맞도록 숫자와 영문자를 반드시 포함한다.
     */
    public static String newTemporary() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            sb.append(TEMP_CHARS.charAt(RANDOM.nextInt(TEMP_CHARS.length())));
        }
        return sb.append((char) ('a' + RANDOM.nextInt(8))).append(2 + RANDOM.nextInt(8)).toString();
    }

    private static String sha256(String str) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(str.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
