package gu.common;

import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

/**
 * 2단계 인증(TOTP, RFC 6238). Google Authenticator 등의 인증 앱과 호환된다.
 */
public class TotpUtil {
    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int PERIOD = 30;
    private static final String ISSUER = "Groupware9";

    private TotpUtil() {
    }

    public static String newSecret() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 32; i++) {
            sb.append(BASE32.charAt(random.nextInt(32)));
        }
        return sb.toString();
    }

    /**
     * 인증번호가 맞으면 그 번호의 순번, 아니면 -1. 시계 오차를 고려해서 앞뒤 30초까지 허용하고, last 이하의 순번은 이미 사용한 것으로 본다.
     */
    public static long verify(String secret, String code, long last) {
        if (code == null || !code.trim().matches("\\d{6}")) {
            return -1;
        }
        long now = System.currentTimeMillis() / 1000 / PERIOD;
        for (long step = now - 1; step <= now + 1; step++) {
            if (step > last && getCode(secret, step).equals(code.trim())) {
                return step;
            }
        }
        return -1;
    }

    static String getCode(String secret, long step) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(decode(secret), "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());
            int offset = hash[hash.length - 1] & 0xf;
            int value = ByteBuffer.wrap(hash, offset, 4).getInt() & 0x7fffffff;
            return String.format("%06d", value % 1_000_000);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static byte[] decode(String secret) {
        ByteBuffer ret = ByteBuffer.allocate(secret.length() * 5 / 8);
        int buffer = 0;
        int bits = 0;
        for (char c : secret.toCharArray()) {
            buffer = (buffer << 5) | BASE32.indexOf(c);
            bits += 5;
            if (bits >= 8) {
                bits -= 8;
                ret.put((byte) (buffer >> bits));
                buffer &= (1 << bits) - 1;
            }
        }
        return ret.array();
    }

    /**
     * 인증 앱에 등록할 QR 코드(SVG).
     */
    public static String getQrSvg(String userid, String secret) {
        String url = "otpauth://totp/" + ISSUER + ":" + URLEncoder.encode(userid, StandardCharsets.UTF_8).replace("+", "%20")
                + "?secret=" + secret + "&issuer=" + ISSUER;
        try {
            BitMatrix matrix = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 0, 0, Map.of(EncodeHintType.MARGIN, 2));
            StringBuilder path = new StringBuilder();
            for (int y = 0; y < matrix.getHeight(); y++) {
                for (int x = 0; x < matrix.getWidth(); x++) {
                    if (matrix.get(x, y)) {
                        path.append('M').append(x).append(' ').append(y).append("h1v1h-1z");
                    }
                }
            }
            return "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"200\" height=\"200\" shape-rendering=\"crispEdges\" viewBox=\"0 0 "
                    + matrix.getWidth() + " " + matrix.getHeight() + "\"><rect width=\"100%\" height=\"100%\" fill=\"#fff\"/><path d=\"" + path + "\"/></svg>";
        } catch (WriterException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
