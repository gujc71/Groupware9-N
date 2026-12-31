package gu.admin.ui;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Iterator;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.web.multipart.MultipartFile;

import gu.common.FileUtil;
import gu.common.LocaleMessage;
import gu.common.UserError;

/**
 * 로고와 파비콘. 로그인하지 않은 사람에게도 보내므로 올린 파일을 그대로 쓰지 않고 PNG로 다시 만들어 저장한다.
 */
public class UiImage {
    static final long MAX_SIZE = 2 * 1024 * 1024;
    static final int MAX_PIXEL = 4000;

    private UiImage() {
    }

    /**
     * 크기를 줄여서 저장하고 파일명을 반환. 선택한 파일이 없으면 null
     */
    static String save(MultipartFile file, String label, int maxWidth, int maxHeight) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_SIZE) {
            throw new UserError(label + ": 2MB 이하의 파일을 선택해 주세요.");
        }
        BufferedImage image = resize(read(file, label), maxWidth, maxHeight);

        String newName = FileUtil.getNewName();
        String path = FileUtil.getRealPath(LocaleMessage.getMessage("info.filePath"), newName);
        FileUtil.makeBasePath(path);
        try {
            ImageIO.write(image, "png", new File(path + newName));
        } catch (IOException ex) {
            throw new UncheckedIOException("image save failed: " + newName, ex);
        }
        return newName;
    }

    static void delete(String realname) {
        if (realname != null) {
            FileUtil.getFile(realname).delete();
        }
    }

    /**
     * 작은 파일에 아주 큰 그림이 들어 있을 수 있으므로 크기를 먼저 확인하고 읽는다.
     */
    private static BufferedImage read(MultipartFile file, String label) {
        try (ImageInputStream in = ImageIO.createImageInputStream(file.getInputStream())) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (readers.hasNext()) {
                ImageReader reader = readers.next();
                try {
                    String format = reader.getFormatName().toLowerCase();
                    if ("png".equals(format) || "jpeg".equals(format)) {
                        reader.setInput(in);
                        if (reader.getWidth(0) > MAX_PIXEL || reader.getHeight(0) > MAX_PIXEL) {
                            throw new UserError(label + ": 가로, 세로 " + MAX_PIXEL + "픽셀 이하의 그림을 선택해 주세요.");
                        }
                        return reader.read(0);
                    }
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException ex) {      // 손상된 파일
            throw new UserError(label + ": 그림을 읽을 수 없습니다.");
        }
        throw new UserError(label + ": PNG나 JPG 파일을 선택해 주세요.");
    }

    private static BufferedImage resize(BufferedImage src, int maxWidth, int maxHeight) {
        double rate = Math.min(1, Math.min((double) maxWidth / src.getWidth(), (double) maxHeight / src.getHeight()));
        int width = Math.max(1, (int) Math.round(src.getWidth() * rate));
        int height = Math.max(1, (int) Math.round(src.getHeight() * rate));
        // 한 번에 많이 줄이면 거칠어지므로 절반씩 줄인다
        BufferedImage image = src;
        while (image.getWidth() / 2 > width && image.getHeight() / 2 > height) {
            image = draw(image, image.getWidth() / 2, image.getHeight() / 2);
        }
        return draw(image, width, height);
    }

    private static BufferedImage draw(BufferedImage src, int width, int height) {
        BufferedImage ret = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = ret.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(src, 0, 0, width, height, null);
        g2.dispose();
        return ret;
    }
}
