package gu.common;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import gu.etc.AuditSvc;
import gu.etc.EtcSvc;

@Controller
public class FileDownloadCtr {
    static final Logger LOGGER = LoggerFactory.getLogger(FileDownloadCtr.class);

    private final EtcSvc etcSvc;
    private final AuditSvc auditSvc;

    public FileDownloadCtr(EtcSvc etcSvc, AuditSvc auditSvc) {
        this.etcSvc = etcSvc;
        this.auditSvc = auditSvc;
    }

    /**
     * 파일(첨부파일, 이미지등) 다운로드.
     */
    @GetMapping("/fileDownload")
    public void fileDownload(HttpServletRequest request,HttpServletResponse response) {
        String filename = request.getParameter("filename");
        String downname = request.getParameter("downname");
        
        // 저장 폴더 밖의 파일을 요청하지 못하도록 경로 문자를 허용하지 않는다.
        // 윈도우는 이름 끝의 점을 무시하므로 권한 검사를 피하지 못하도록 점으로 끝나는 이름도 막는다.
        if (downname == null || !downname.matches("[\\w.\\-]{3,}[\\w\\-]")) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        
        if (filename == null || "".equals(filename)) {
            filename = downname;
        }
        
        try {
            filename = URLEncoder.encode(filename, "UTF-8").replace("+", "%20");
        } catch (UnsupportedEncodingException ex) {
            LOGGER.error("UnsupportedEncodingException", ex);
        }
        
        File targetFile = FileUtil.getFile(downname);
        if (!targetFile.isFile()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        
        // 게시글과 메일의 첨부파일은 그 글이나 메일을 볼 수 있는 사람만 받을 수 있다.
        // 등록되지 않은 파일은 사진과 본문 이미지뿐이므로 이미지만 허용한다. (글에서 뺀 첨부파일 등은 막힌다)
        Boolean auth = etcSvc.selectFileAuth(downname, request.getSession().getAttribute("userno").toString());
        if (auth == null ? !isImage(targetFile) : !auth) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        
        if (auth != null && !"image".equals(request.getHeader("Sec-Fetch-Dest"))) {     // 대화방에 표시한 그림은 제외
            auditSvc.insertAudit(request, "다운로드", request.getParameter("filename") + " (" + downname + ")");
        }
        
        // 파일명 지정
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"; filename*=UTF-8''" + filename);
        // 사진과 본문 이미지는 바뀌지 않으므로 브라우저가 하루 동안 다시 요청하지 않게 한다. 첨부파일은 매번 권한을 확인한다.
        response.setHeader("Cache-Control", auth == null ? "private, max-age=86400" : "private, no-store");
        response.setContentLengthLong(targetFile.length());
        try {
            Files.copy(targetFile.toPath(), response.getOutputStream());
        } catch (IOException ex) {      // 받는 중에 취소한 경우 포함
            LOGGER.warn("fileDownload: {}", ex.toString());
        }
    }

    /**
     * 파일 내용의 앞부분으로 이미지인지 확인. (저장된 이름에는 확장자가 없다)
     */
    public static boolean isImage(File file) {
        String head;
        try (InputStream in = Files.newInputStream(file.toPath())) {
            head = new String(in.readNBytes(12), StandardCharsets.ISO_8859_1);
        } catch (IOException ex) {
            return false;
        }
        return head.startsWith("\u0089PNG") || head.startsWith("\u00ff\u00d8\u00ff") || head.startsWith("GIF8") || head.startsWith("BM")
            || (head.startsWith("RIFF") && head.endsWith("WEBP")) || head.startsWith("ftypavi", 4);
    }
    
}
