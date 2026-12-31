package gu.common;

import java.io.File;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

@Controller
public class EditorUploadCtr {
    private static final int MAX_MB = 20;

    /**
     * 웹에디터의 본문 이미지 업로드 처리. 이미지가 아닌 파일은 저장하지 않는다. ({"url": "..."} 반환)
     */
    @PostMapping("/editorImageUpload")
    @ResponseBody
    public Map<String, ?> upload(HttpServletRequest request, MultipartFile upload) {
        if (upload == null || upload.isEmpty()) {
            throw new UserError("이미지를 선택해 주세요.");
        }
        if (upload.getSize() > MAX_MB * 1024L * 1024) {
            throw new UserError("본문 이미지는 " + MAX_MB + "MB까지 올릴 수 있습니다.");
        }
        String filePath = LocaleMessage.getMessage("info.filePath");
        String newName = FileUtil.getNewName();
            
        File file = new File(FileUtil.saveFileOne(upload, filePath + "/" + newName.substring(0,4) + "/", newName));
        if (!FileDownloadCtr.isImage(file)) {
            file.delete();
            throw new UserError("PNG, JPG, GIF, BMP, WEBP, AVIF 이미지만 본문에 넣을 수 있습니다.");
        }

        String url = request.getRequestURL().toString();
        Integer inx = url.lastIndexOf("/");
        url = url.substring(0, inx);
        url = url + "/fileDownload?downname=" + newName;
        
        return Map.of("url", url);
    }
    
}
