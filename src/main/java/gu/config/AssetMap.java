package gu.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.AbstractMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.ServletContext;

/**
 * JS와 CSS의 주소. 내용이 바뀌면 주소도 바뀌어 브라우저가 새로 받는다. JSP에서 ${asset['js/groupware.js']}로 쓴다.
 */
class AssetMap extends AbstractMap<String, String> {
    private record Version(long modified, String hash) {}

    private final ServletContext context;
    private final Map<String, Version> versions = new ConcurrentHashMap<>();

    AssetMap(ServletContext context) {
        this.context = context;
    }

    @Override
    public String get(Object key) {
        String path = (String) key;
        String real = context.getRealPath("/" + path);
        long modified = real == null ? 0 : new File(real).lastModified();       // 개발할 때 고친 파일
        Version version = versions.get(path);
        if (version == null || version.modified() != modified) {
            version = new Version(modified, hash(path));
            versions.put(path, version);
        }
        return path + "?v=" + version.hash();
    }

    private String hash(String path) {
        try (InputStream in = context.getResourceAsStream("/" + path)) {
            if (in == null) {
                throw new IllegalArgumentException("없는 파일입니다: " + path);
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            new DigestInputStream(in, digest).transferTo(OutputStream.nullOutputStream());
            return HexFormat.of().formatHex(digest.digest(), 0, 6);
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public Set<Entry<String, String>> entrySet() {
        return Set.of();
    }
}
