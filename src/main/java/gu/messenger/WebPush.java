package gu.messenger;

import java.math.BigInteger;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPrivateKeySpec;
import java.security.spec.ECPublicKeySpec;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 웹 푸시의 암호화(RFC 8291, aes128gcm)와 서버 인증(VAPID, RFC 8292).
 * 푸시 서비스(구글, 모질라 등)를 거쳐 가지만 내용은 받는 브라우저만 풀 수 있다.
 */
final class WebPush {
    static final Base64.Encoder ENC = Base64.getUrlEncoder().withoutPadding();
    static final Base64.Decoder DEC = Base64.getUrlDecoder();
    private static final SecureRandom RANDOM = new SecureRandom();

    private WebPush() {
    }

    /**
     * 새 서버 키: {공개키, 개인키}
     */
    static String[] newKeys() throws GeneralSecurityException {
        KeyPair pair = newPair();
        return new String[] {ENC.encodeToString(toBytes((ECPublicKey) pair.getPublic())), ENC.encodeToString(fix(((ECPrivateKey) pair.getPrivate()).getS()))};
    }

    static byte[] encrypt(byte[] text, String clientKey, String auth) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return encrypt(text, DEC.decode(clientKey), DEC.decode(auth), newPair(), salt);
    }

    static byte[] encrypt(byte[] text, byte[] clientKey, byte[] auth, KeyPair server, byte[] salt) throws GeneralSecurityException {
        byte[] serverKey = toBytes((ECPublicKey) server.getPublic());
        KeyAgreement agreement = KeyAgreement.getInstance("ECDH");
        agreement.init(server.getPrivate());
        agreement.doPhase(toPublicKey(clientKey), true);

        byte[] ikm = hmac(hmac(auth, agreement.generateSecret()), concat(ascii("WebPush: info\0"), clientKey, serverKey, new byte[] {1}));
        byte[] prk = hmac(salt, ikm);
        byte[] key = Arrays.copyOf(hmac(prk, ascii("Content-Encoding: aes128gcm\0\1")), 16);
        byte[] nonce = Arrays.copyOf(hmac(prk, ascii("Content-Encoding: nonce\0\1")), 12);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
        byte[] body = cipher.doFinal(concat(text, new byte[] {2}));     // 2: 마지막 레코드
        return concat(salt, ByteBuffer.allocate(4).putInt(4096).array(), new byte[] {(byte) serverKey.length}, serverKey, body);
    }

    /**
     * Authorization 헤더
     */
    static String authorization(String url, String publicKey, String privateKey, String contact) throws GeneralSecurityException {
        URI uri = URI.create(url);
        String head = ENC.encodeToString(ascii("{\"typ\":\"JWT\",\"alg\":\"ES256\"}"));
        String body = ENC.encodeToString(ascii("{\"aud\":\"" + uri.getScheme() + "://" + uri.getAuthority() + "\",\"exp\":" + (System.currentTimeMillis() / 1000 + 12 * 3600)
                + ",\"sub\":\"" + contact.replaceAll("[\"\\\\]", "") + "\"}"));
        Signature sign = Signature.getInstance("SHA256withECDSAinP1363Format");
        sign.initSign(toPrivateKey(privateKey));
        sign.update(ascii(head + "." + body));
        return "vapid t=" + head + "." + body + "." + ENC.encodeToString(sign.sign()) + ", k=" + publicKey;
    }

    private static KeyPair newPair() throws GeneralSecurityException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"), RANDOM);
        return generator.generateKeyPair();
    }

    private static ECParameterSpec curve() throws GeneralSecurityException {
        AlgorithmParameters params = AlgorithmParameters.getInstance("EC");
        params.init(new ECGenParameterSpec("secp256r1"));
        return params.getParameterSpec(ECParameterSpec.class);
    }

    static ECPublicKey toPublicKey(byte[] key) throws GeneralSecurityException {
        if (key.length != 65 || key[0] != 4) {
            throw new GeneralSecurityException("public key");
        }
        ECPoint point = new ECPoint(new BigInteger(1, Arrays.copyOfRange(key, 1, 33)), new BigInteger(1, Arrays.copyOfRange(key, 33, 65)));
        return (ECPublicKey) KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(point, curve()));
    }

    static PrivateKey toPrivateKey(String key) throws GeneralSecurityException {
        return KeyFactory.getInstance("EC").generatePrivate(new ECPrivateKeySpec(new BigInteger(1, DEC.decode(key)), curve()));
    }

    static byte[] toBytes(ECPublicKey key) {
        return concat(new byte[] {4}, fix(key.getW().getAffineX()), fix(key.getW().getAffineY()));
    }

    /** 32바이트로 맞춘다 */
    private static byte[] fix(BigInteger value) {
        byte[] src = value.toByteArray(), ret = new byte[32];
        int length = Math.min(src.length, 32);
        System.arraycopy(src, src.length - length, ret, 32 - length, length);
        return ret;
    }

    private static byte[] hmac(byte[] key, byte[] data) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data);
    }

    private static byte[] ascii(String str) {
        return str.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] concat(byte[]... parts) {
        ByteBuffer ret = ByteBuffer.allocate(Arrays.stream(parts).mapToInt(p -> p.length).sum());
        Arrays.stream(parts).forEach(ret::put);
        return ret.array();
    }
}
