package gu.common;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 메일 비밀번호처럼 원래 값이 필요한 비밀 정보의 암호화(AES-GCM).
 * 키는 환경변수 APP_SECRET, 없으면 홈 폴더의 .groupware9/secret.key(처음 사용할 때 자동 생성)를 사용한다.
 * 키를 잃어버리거나 바꾸면 이전 값은 복호화할 수 없으므로 DB와 따로 백업해야 한다.
 */
public class CryptoUtil {
    private static final String PREFIX = "{enc}";
    private static final int IV_LENGTH = 12;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static volatile SecretKeySpec key;

    private CryptoUtil() {
    }

    public static boolean isEncrypted(String value) {
        return value != null && value.startsWith(PREFIX);
    }

    public static String encrypt(String value) {
        if (value == null) {
            return null;
        }
        byte[] iv = new byte[IV_LENGTH];
        RANDOM.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, getKey(), new GCMParameterSpec(128, iv));
            byte[] body = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
            byte[] ret = Arrays.copyOf(iv, iv.length + body.length);
            System.arraycopy(body, 0, ret, iv.length, body.length);
            return PREFIX + Base64.getEncoder().encodeToString(ret);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("encrypt failed", ex);
        }
    }

    /**
     * 복호화. 암호화하지 않은 이전 값은 그대로 반환한다.
     */
    public static String decrypt(String value) {
        if (!isEncrypted(value)) {
            return value;
        }
        try {
            byte[] data = Base64.getDecoder().decode(value.substring(PREFIX.length()));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, getKey(), new GCMParameterSpec(128, data, 0, IV_LENGTH));
            return new String(cipher.doFinal(data, IV_LENGTH, data.length - IV_LENGTH), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("decrypt failed: APP_SECRET 또는 secret.key가 바뀌었는지 확인하세요.", ex);
        }
    }

    private static SecretKeySpec getKey() {
        if (key == null) {
            synchronized (CryptoUtil.class) {
                if (key == null) {
                    key = loadKey();
                }
            }
        }
        return key;
    }

    private static SecretKeySpec loadKey() {
        String secret = System.getenv("APP_SECRET");
        try {
            if (secret == null || secret.isBlank()) {
                secret = readKeyFile();
            }
            return new SecretKeySpec(MessageDigest.getInstance("SHA-256").digest(secret.trim().getBytes(StandardCharsets.UTF_8)), "AES");
        } catch (IOException ex) {
            throw new UncheckedIOException("secret.key", ex);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String readKeyFile() throws IOException {
        Path path = Path.of(System.getProperty("user.home"), ".groupware9", "secret.key");
        if (!Files.exists(path)) {
            byte[] random = new byte[32];
            RANDOM.nextBytes(random);
            Files.createDirectories(path.getParent());
            try {
                Files.writeString(path, Base64.getEncoder().encodeToString(random), StandardOpenOption.CREATE_NEW);
            } catch (FileAlreadyExistsException ex) {
                // 동시에 시작한 다른 서버가 먼저 만든 경우: 그 키를 사용한다.
            }
        }
        return Files.readString(path);
    }
}
