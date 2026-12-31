package gu.messenger;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import gu.common.FileDownloadCtr;
import gu.common.FileUtil;
import gu.common.FileVO;
import gu.common.UserError;

/**
 * 메신저로 보내는 파일: 확장자와 악성코드 검사, 작은 그림 만들기.
 * 악성코드 검사는 환경변수 CLAMAV(호스트:포트)로 ClamAV의 clamd를 지정했을 때만 한다. 지정했는데 검사하지 못하면 받지 않는다.
 */
@Service
public class MessengerFileSvc {
    private static final Logger LOGGER = LoggerFactory.getLogger(MessengerFileSvc.class);
    static final int MAX_FILES = 20;
    private static final int THUMB_SIZE = 480;
    private static final long MAX_PIXEL = 100_000_000L;

    private final MessengerAdminSvc messengerAdminSvc;

    public MessengerFileSvc(MessengerAdminSvc messengerAdminSvc) {
        this.messengerAdminSvc = messengerAdminSvc;
    }

    /**
     * 검사하고 저장한다. 하나라도 보낼 수 없으면 모두 저장하지 않는다.
     */
    public List<MessageVO> saveFiles(List<MultipartFile> uploads) {
        List<MultipartFile> files = uploads == null ? List.of() : uploads.stream().filter(f -> !f.isEmpty()).toList();
        if (files.isEmpty()) {
            throw new UserError("보낼 파일을 선택해 주세요. 빈 파일은 보낼 수 없습니다.");
        }
        if (files.size() > MAX_FILES) {
            throw new UserError("파일은 한 번에 " + MAX_FILES + "개까지 보낼 수 있습니다.");
        }
        files.forEach(this::check);

        List<MessageVO> ret = new ArrayList<MessageVO>();
        try {
            for (MultipartFile upload : files) {
                FileVO file = new FileUtil().saveFile(upload);
                MessageVO message = new MessageVO();
                message.setMmtype("F");
                message.setMmcontents(file.getFilename());
                message.setRealname(file.getRealname());
                message.setFilesize(file.getFilesize());
                ret.add(message);
                message.setThumbyn(makeThumb(file.getRealname()) ? "Y" : "N");
            }
        } catch (RuntimeException ex) {
            ret.forEach(m -> deleteFile(m.getRealname()));
            throw ex;
        }
        return ret;
    }

    private void check(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (messengerAdminSvc.selectConfig().isBlocked(name)) {
            throw new UserError("보안을 위해 보낼 수 없는 형식입니다: " + name);
        }
        try {
            try (InputStream in = file.getInputStream()) {
                if (new String(in.readNBytes(2), StandardCharsets.ISO_8859_1).equals("MZ") && messengerAdminSvc.selectConfig().isBlocked("a.exe")) {     // 이름을 바꾼 실행 파일
                    throw new UserError("실행 파일은 보낼 수 없습니다: " + name);
                }
            }
            scan(file);
        } catch (IOException ex) {
            LOGGER.error("file check: {}", ex.toString());
            throw new UserError("파일을 검사하지 못해서 보내지 않았습니다. 관리자에게 문의해 주세요.");
        }
    }

    /**
     * clamd의 INSTREAM: 길이(4바이트)와 내용을 나누어 보내고 0으로 끝낸다.
     */
    private void scan(MultipartFile file) throws IOException {
        String host = System.getenv("CLAMAV");
        if (host == null || host.isBlank()) {
            return;
        }
        String[] parts = host.trim().split(":");
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(parts[0], parts.length > 1 ? Integer.parseInt(parts[1]) : 3310), 3000);
            socket.setSoTimeout(60_000);
            DataOutputStream out = new DataOutputStream(socket.getOutputStream());
            out.write("zINSTREAM\0".getBytes(StandardCharsets.US_ASCII));
            try (InputStream in = file.getInputStream()) {
                byte[] buffer = new byte[64 * 1024];
                for (int length = in.read(buffer); length > 0; length = in.read(buffer)) {
                    out.writeInt(length);
                    out.write(buffer, 0, length);
                }
            }
            out.writeInt(0);
            out.flush();
            String result = new String(socket.getInputStream().readAllBytes(), StandardCharsets.US_ASCII).trim();
            if (result.contains("FOUND")) {
                LOGGER.warn("malware: {} {}", file.getOriginalFilename(), result);
                throw new UserError("악성코드가 발견되어 보내지 않았습니다: " + file.getOriginalFilename());
            }
            if (!result.contains("OK")) {
                throw new IOException("clamd: " + result);
            }
        }
    }

    /* =============================================================== 작은 그림 */

    /**
     * 작은 그림의 파일. 이름의 ~ 때문에 fileDownload로는 받을 수 없고 권한을 확인하는 /messengerThumb로만 볼 수 있다.
     */
    static File getThumb(String realname) {
        return FileUtil.getFile(realname + "~t");
    }

    /**
     * 큰 그림이면 작은 그림을 만든다. 만들지 않았으면 false (원본을 표시한다)
     */
    private boolean makeThumb(String realname) {
        File file = FileUtil.getFile(realname);
        if (!FileDownloadCtr.isImage(file)) {
            return false;
        }
        try (ImageInputStream in = ImageIO.createImageInputStream(file)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                return false;       // webp 등
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int width = reader.getWidth(0), height = reader.getHeight(0), size = Math.max(width, height);
                if ((long) width * height > MAX_PIXEL || (size <= THUMB_SIZE && file.length() < 200_000) || "gif".equalsIgnoreCase(reader.getFormatName())) {
                    return false;   // 움직이는 그림은 원본을 표시한다
                }
                // 큰 사진을 모두 메모리에 올리지 않도록 건너뛰며 읽는다
                ImageReadParam param = reader.getDefaultReadParam();
                int step = Math.max(1, size / (THUMB_SIZE * 2));
                param.setSourceSubsampling(step, step, 0, 0);
                BufferedImage thumb = resize(reader.read(0, param), getOrientation(file));
                File target = new File(file.getParentFile(), realname + "~t");
                return ImageIO.write(thumb, "jpg", target);
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException ex) {       // 깨진 그림. 파일로는 보낼 수 있다
            LOGGER.warn("thumbnail: {}", ex.toString());
            return false;
        }
    }

    private BufferedImage resize(BufferedImage src, int orientation) {
        double scale = Math.min(1, (double) THUMB_SIZE / Math.max(src.getWidth(), src.getHeight()));
        int width = Math.max(1, (int) Math.round(src.getWidth() * scale)), height = Math.max(1, (int) Math.round(src.getHeight() * scale));
        boolean turn = orientation == 6 || orientation == 8;
        BufferedImage ret = new BufferedImage(turn ? height : width, turn ? width : height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = ret.createGraphics();
        g2.setColor(java.awt.Color.WHITE);      // 투명한 그림의 바탕
        g2.fillRect(0, 0, ret.getWidth(), ret.getHeight());
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AffineTransform move = new AffineTransform();
        if (orientation == 6) {
            move.translate(height, 0);
            move.quadrantRotate(1);
        } else if (orientation == 8) {
            move.translate(0, width);
            move.quadrantRotate(3);
        } else if (orientation == 3) {
            move.translate(width, height);
            move.quadrantRotate(2);
        }
        g2.transform(move);
        g2.drawImage(src, 0, 0, width, height, null);
        g2.dispose();
        return ret;
    }

    /**
     * 휴대폰 사진(JPEG)의 방향(EXIF 0x0112). 3: 180도, 6: 오른쪽으로 90도, 8: 왼쪽으로 90도. 없으면 1
     */
    static int getOrientation(File file) {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file.toPath())))) {
            if (in.readUnsignedShort() != 0xFFD8) {
                return 1;
            }
            while (true) {
                int marker = in.readUnsignedShort(), length = in.readUnsignedShort() - 2;
                if ((marker & 0xFF00) != 0xFF00 || marker == 0xFFDA || length < 0) {
                    return 1;
                }
                byte[] data = in.readNBytes(length);
                if (marker == 0xFFE1 && data.length > 20 && new String(data, 0, 4, StandardCharsets.US_ASCII).equals("Exif")) {
                    java.nio.ByteBuffer tiff = java.nio.ByteBuffer.wrap(data, 6, data.length - 6).slice();
                    tiff.order(tiff.get(0) == 'I' ? java.nio.ByteOrder.LITTLE_ENDIAN : java.nio.ByteOrder.BIG_ENDIAN);
                    int start = tiff.getInt(4), count = tiff.getShort(start);
                    for (int i = 0; i < count; i++) {
                        if (tiff.getShort(start + 2 + i * 12) == 0x0112) {
                            return tiff.getShort(start + 2 + i * 12 + 8);
                        }
                    }
                    return 1;
                }
            }
        } catch (IOException | RuntimeException ex) {
            return 1;
        }
    }

    /**
     * 그림의 Content-Type. 그림이 아니면 null
     */
    static String getImageType(File file) {
        if (!file.isFile() || !FileDownloadCtr.isImage(file)) {
            return null;
        }
        try (InputStream in = Files.newInputStream(file.toPath())) {
            byte[] head = in.readNBytes(12);
            return switch (head[0] & 0xFF) {
                case 0x89 -> "image/png";
                case 0xFF -> "image/jpeg";
                case 'G' -> "image/gif";
                case 'B' -> "image/bmp";
                case 'R' -> "image/webp";
                default -> "image/avif";
            };
        } catch (IOException ex) {
            return null;
        }
    }

    /**
     * 원본과 작은 그림을 지운다.
     */
    public void deleteFile(String realname) {
        if (realname == null) {
            return;
        }
        for (File file : List.of(FileUtil.getFile(realname), getThumb(realname))) {
            try {
                Files.deleteIfExists(file.toPath());
            } catch (IOException ex) {
                LOGGER.warn("file delete: {}", ex.toString());
            }
        }
    }
}
