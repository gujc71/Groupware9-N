package gu.common;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.multipart.MultipartFile;

public class FileUtil {
    static final Logger LOGGER = LoggerFactory.getLogger(FileUtil.class);
    private static final DateTimeFormatter NAME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    static final Integer IMG_WIDTH = 100;
    static final Integer IMG_HEIGHT = 100;
    private static final long MAX_PIXEL = 50_000_000L;
    static final int MAX_FILENAME = 100;
    
    /**
     * 파일 업로드.
     */
    public FileVO saveFile(MultipartFile uploadfile) {
        if (uploadfile == null || uploadfile.getSize()  ==  0) {
           return null;
        }
            
        String filePath = LocaleMessage.getMessage("info.filePath");
        String newName = getNewName();
        filePath = getRealPath(filePath, newName);

        saveFileOne(uploadfile, filePath, newName);
            
        FileVO fileInfo = new FileVO();
        fileInfo.setFilename(cutFilename(uploadfile.getOriginalFilename()));
        fileInfo.setRealname(newName);
        fileInfo.setFilesize(uploadfile.getSize());

        return fileInfo;
    }    
    
    /**
     * 멀티 파일 업로드.
     */
    public List<FileVO> saveAllFiles(List<MultipartFile> upfiles) {
        List<FileVO> fileList = new ArrayList<FileVO>();
        String filePath = LocaleMessage.getMessage("info.filePath");

        if (upfiles == null) {      // 업로드 필드가 없는 요청
            return fileList;
        }
        for (MultipartFile uploadfile : upfiles ) {
            if (uploadfile.getSize() == 0) {
                continue;
            }
            
            String newName = getNewName();
            
            saveFileOne(uploadfile, getRealPath(filePath, newName), newName);
            
            FileVO fileInfo = new FileVO();
            fileInfo.setFilename(cutFilename(uploadfile.getOriginalFilename()));
            fileInfo.setRealname(newName);
            fileInfo.setFilesize(uploadfile.getSize());
            fileList.add(fileInfo);
        }
        return fileList;
    }     

    /**
     * 실제 파일 저장. 실패하면 UncheckedIOException.
     */
    public static String saveFileOne(MultipartFile file, String basePath, String fileName) {
        if (file  ==  null || file.getName().equals("") || file.getSize() < 1) {
            return null;
        }
     
        makeBasePath(basePath);
        String serverFullPath = basePath + fileName;
  
        File targetFile = new File(serverFullPath).getAbsoluteFile(); // 상대 경로는 업로드 임시폴더 기준으로 저장됨
        try {
            file.transferTo(targetFile);
        } catch (IOException ex) {
            // 파일 없이 첨부로 등록되지 않도록 저장을 중단한다.
            throw new UncheckedIOException("file save failed: " + fileName, ex);
        }
        
        return serverFullPath;
    }
    
    /**
     * 이미지 파일 업로드 및 resize.
     */
    public FileVO saveImage(MultipartFile file) {
        if (file  ==  null || file.getName().equals("") || file.getSize() < 1) {
            return null;
        }
    
        String filePath = LocaleMessage.getMessage("info.filePath");
        String newName = getNewName();
        String basePath = getRealPath(filePath, newName);
        String serverFullPath = basePath + newName;
        String ext = getFileExtension(file.getOriginalFilename());
        makeBasePath(basePath);

        File targetFile = new File(serverFullPath).getAbsoluteFile(); // 상대 경로는 업로드 임시폴더 기준으로 저장됨
        try {
            file.transferTo(targetFile);
            BufferedImage srcImage = readImage(targetFile);
            if (srcImage == null) {     // 이미지가 아님
                targetFile.delete();
                return null;
            }
            int type = srcImage.getType() == 0 ? BufferedImage.TYPE_INT_ARGB : srcImage.getType();
            if (srcImage.getWidth() > IMG_WIDTH && srcImage.getHeight() > IMG_HEIGHT ) {
                BufferedImage resizeImageJpg = resizeImage(srcImage, type);
                // 저장할 수 없는 형식이면 원본을 그대로 사용한다.
                if (ImageIO.write(resizeImageJpg, ext, new File(serverFullPath + "1"))) {
                    newName += "1";
                    targetFile.delete();
                }
            }
        } catch (IOException ex) {
            LOGGER.error("IOException:saveImage", ex);
            targetFile.delete();
            return null;
        } catch (UserError ex) {
            targetFile.delete();
            throw ex;
        }
       
        FileVO fileInfo = new FileVO();
        fileInfo.setFilename(file.getOriginalFilename());
        fileInfo.setRealname(newName);
        fileInfo.setFilesize(file.getSize());

        return fileInfo;
    }   
   
    /**
     * 작은 파일에 아주 큰 그림이 들어 있을 수 있으므로 크기를 먼저 확인하고, 큰 사진은 건너뛰며 읽는다. 이미지가 아니면 null
     */
    private static BufferedImage readImage(File file) throws IOException {
        try (ImageInputStream in = ImageIO.createImageInputStream(file)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if ((long) width * height > MAX_PIXEL) {
                    throw new UserError("사진이 너무 큽니다. 크기를 줄여서 올려 주세요.");
                }
                int step = Math.max(1, Math.min(width / IMG_WIDTH, height / IMG_HEIGHT) / 4);
                ImageReadParam param = reader.getDefaultReadParam();
                param.setSourceSubsampling(step, step, 0, 0);
                return reader.read(0, param);
            } finally {
                reader.dispose();
            }
        }
    }

    private static BufferedImage resizeImage(BufferedImage srcImage, int type) {
        BufferedImage resizedImage = new BufferedImage(IMG_WIDTH, IMG_HEIGHT, type);
        Graphics2D g2 = resizedImage.createGraphics();
        g2.drawImage(srcImage, 0, 0, IMG_WIDTH, IMG_HEIGHT, null);
        g2.dispose();

        return resizedImage;
    }

    /**
     * 파일 저장 경로 생성.
     */
    public static void makeBasePath(String path) {
        File dir = new File(path); 
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }
    
    /**
     * 날짜로 새로운 파일명 부여. 동시에 여러 개를 저장해도 겹치지 않도록 6자리 난수를 붙인다.
     */
    public static String getNewName() {
        return NAME_FORMAT.format(LocalDateTime.now()) + String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
    }
    
    /**
     * 파일명을 저장할 수 있는 길이(100자)로 자른다. 확장자는 유지한다.
     */
    public static String cutFilename(String filename) {
        if (filename == null || filename.length() <= MAX_FILENAME) {
            return filename;
        }
        int dot = filename.lastIndexOf(".");
        String ext = dot > 0 && filename.length() - dot <= 20 ? filename.substring(dot) : "";
        return filename.substring(0, MAX_FILENAME - ext.length()) + ext;
    }

    public String getFileExtension(String filename) {
          Integer mid = filename.lastIndexOf(".");
          return filename.substring(mid + 1, filename.length());
    }

    /**
     * 저장된 파일. 이전에 저장한 파일은 연도 폴더 없이 저장되어 있을 수 있다. 없으면 존재하지 않는 File
     */
    public static File getFile(String realname) {
        String path = LocaleMessage.getMessage("info.filePath") + "/";
        File file = new File(path + realname.substring(0, 4) + "/" + realname);
        return (file.isFile() ? file : new File(path + realname)).getAbsoluteFile();
    }

    public static String getRealPath(String path, String filename) {
        return path + filename.substring(0,4) + "/";
    }
}
