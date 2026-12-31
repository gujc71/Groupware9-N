package gu.mail;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.Flags;
import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import gu.common.CommonUtil;
import gu.common.Lang;
import gu.common.FileUtil;
import gu.common.FileVO;
import gu.common.UserError;
import gu.etc.EtcSvc;

/**
 * 메일. 받은 메일은 저장하지 않고 메일 서버와 브라우저 사이에서 전달만 한다. 목록의 저장과 원문의 해석은 js/mail.js에서 한다.
 * folder: 메일함 이름, uidvalidity: 목록을 받을 때의 UIDVALIDITY, uids: 콤마로 구분한 메일 번호
 */
@Controller 
public class MailCtr {
    static final Logger LOGGER = LoggerFactory.getLogger(MailCtr.class);
    static final int MAX_UIDS = 1000;       // 한 번에 처리할 메일 수

    private final MailSvc mailSvc;
    private final ImapPool imapPool;
    private final EtcSvc etcSvc;

    public MailCtr(MailSvc mailSvc, ImapPool imapPool, EtcSvc etcSvc) {
        this.mailSvc = mailSvc;
        this.imapPool = imapPool;
        this.etcSvc = etcSvc;
    }
    
    /**
     * 메일함. folder: 메일함 이름. 없으면 받은 메일. 목록은 화면에서 채운다.
     */
    @GetMapping("/receiveMailList")
    public String receiveMailList(HttpServletRequest request, String folder, ModelMap modelMap) {
        MailAccountVO account = mailSvc.selectMailAccount(getUserno(request));
        if (account == null) {
            return "mail/MailAccountGuide";
        }
        modelMap.addAttribute("account", account);
        modelMap.addAttribute("folder", folder);
        return "mail/MailList";
    }

    /**
     * 읽기. 원문은 화면에서 받는다(mailRaw).
     */
    @GetMapping("/mailRead")
    public String mailRead(HttpServletRequest request, String emino, String folder, String uidvalidity, String uid, ModelMap modelMap) {
        modelMap.addAttribute("account", getAccount(request, emino));
        modelMap.addAttribute("folder", folder);
        modelMap.addAttribute("uidvalidity", uidvalidity);
        modelMap.addAttribute("uid", uid);
        return "mail/MailRead";
    }

    /* ---------- 메일 서버. Ajax용 */

    @FunctionalInterface
    private interface VoidWork {
        void run(org.eclipse.angus.mail.imap.IMAPStore store) throws MessagingException, IOException;
    }

    /**
     * 메일 서버에서 처리한 결과를 보낸다. 메일 서버의 오류는 화면에서 안내하도록 error로 보낸다.
     */
    private Object write(HttpServletRequest request, String emino, ImapPool.Work<?> work) {
        MailAccountVO account = getAccount(request, emino);
        try {
            return imapPool.run(account, work);
        } catch (MessagingException | IOException ex) {
            return Map.of("error", getMessage(ex, emino));
        }
    }

    private Object change(HttpServletRequest request, String emino, VoidWork work) {
        return write(request, emino, store -> {
            work.run(store);
            return Map.of("ok", true);
        });
    }

    private String getMessage(Exception ex, String emino) {
        LOGGER.warn("mail server: emino={}, {}", emino, ex.toString());
        return ex instanceof AuthenticationFailedException ? "메일 계정에 로그인하지 못했습니다. 내정보의 메일 계정 설정에서 비밀번호를 확인해 주세요."
                : "메일 서버에서 처리하지 못했습니다. 잠시 뒤에 다시 시도해 주세요.";
    }

    @PostMapping("/mailFolderList")
    @ResponseBody
    public Object mailFolderList(HttpServletRequest request, String emino) {
        return write(request, emino, ImapClient::selectFolders);
    }

    /**
     * 메일함에서 달라진 것. min, next: 받아 둔 범위
     */
    @PostMapping("/mailSync")
    @ResponseBody
    public Object mailSync(HttpServletRequest request, String emino, String folder, long uidvalidity, long min, long next) {
        return write(request, emino, store -> {
            ImapClient.Changes changes = ImapClient.selectChanges(store, folder, uidvalidity, min, next);
            if (!"INBOX".equalsIgnoreCase(folder)) {
                return Map.of("changes", changes);
            }
            // 보고 있는 메일은 다시 알리지 않는다
            mailSvc.updateMailCheck(emino, changes.uidvalidity(), changes.next() - 1, changes.unread());
            return Map.of("changes", changes, "badge", etcSvc.selectMailUnreadCount(getUserno(request)));
        });
    }

    @PostMapping("/mailOlder")
    @ResponseBody
    public Object mailOlder(HttpServletRequest request, String emino, String folder, long uidvalidity, long min) {
        return write(request, emino, store -> ImapClient.selectOlder(store, folder, uidvalidity, min));
    }

    @PostMapping("/mailSearch")
    @ResponseBody
    public Object mailSearch(HttpServletRequest request, String emino, String folder, long uidvalidity, String keyword) {
        if (keyword == null || keyword.isBlank() || keyword.length() > 100) {
            throw new UserError("검색어를 100자 이내로 입력해 주세요.");
        }
        return write(request, emino, store -> ImapClient.search(store, folder, uidvalidity, keyword.trim()));
    }

    /**
     * 메일 원문. 공용 PC의 디스크에 남지 않도록 브라우저가 캐시하지 않게 한다. (보관은 js/mail.js에서 한다)
     */
    @GetMapping("/mailRaw")
    public void mailRaw(HttpServletRequest request, HttpServletResponse response, String emino, String folder, long uidvalidity, long uid) throws IOException {
        MailAccountVO account = getAccount(request, emino);
        response.setContentType("message/rfc822");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Disposition", "attachment; filename=\"mail.eml\"");
        response.setHeader("Cache-Control", "private, no-store");
        try {
            imapPool.run(account, store -> {
                OutputStream out = response.getOutputStream();
                ImapClient.writeRaw(store, folder, uidvalidity, uid, out);
                return null;
            });
        } catch (MessagingException | IOException | UserError ex) {
            if (response.isCommitted()) {       // 받는 중에 끊겼다. 정상으로 끝내면 잘린 원문을 보관하게 된다
                throw new IOException("mailRaw", ex);
            }
            response.reset();
            CommonUtil.writeJson(response, Map.of("error", Lang.translate(ex instanceof UserError ? ex.getMessage() : getMessage(ex, emino))));
        }
    }

    /**
     * 읽음, 별표. flag: seen, flagged
     */
    @PostMapping("/mailFlagSave")
    @ResponseBody
    public Object mailFlagSave(HttpServletRequest request, String emino, String folder, long uidvalidity, String uids, String flag, boolean value) {
        Flags.Flag item = "flagged".equals(flag) ? Flags.Flag.FLAGGED : Flags.Flag.SEEN;
        long[] list = toUids(uids);
        return change(request, emino, store -> ImapClient.saveFlag(store, folder, uidvalidity, list, item, value));
    }

    @PostMapping("/mailMove")
    @ResponseBody
    public Object mailMove(HttpServletRequest request, String emino, String folder, long uidvalidity, String uids, String target) {
        long[] list = toUids(uids);
        return change(request, emino, store -> ImapClient.move(store, folder, uidvalidity, list, target));
    }

    /**
     * 삭제. 휴지통에 있는 메일이면 완전히 삭제한다.
     */
    @PostMapping("/mailDelete")
    @ResponseBody
    public Object mailDelete(HttpServletRequest request, String emino, String folder, long uidvalidity, String uids) {
        long[] list = toUids(uids);
        return change(request, emino, store -> ImapClient.delete(store, folder, uidvalidity, list));
    }

    /**
     * 메일함 추가, 이름 변경. folder: 이름을 바꿀 메일함
     */
    @PostMapping("/mailFolderSave")
    @ResponseBody
    public Object mailFolderSave(HttpServletRequest request, String emino, String folder, String name) {
        String text = name == null ? "" : name.trim();
        if (text.isEmpty() || text.length() > 50 || text.matches(".*[%*\"\\\\\\p{Cntrl}].*")) {
            throw new UserError("메일함 이름을 50자까지 입력해 주세요. % * \" \\ 는 사용할 수 없습니다.");
        }
        return change(request, emino, store -> ImapClient.saveFolder(store, folder, text));
    }

    @PostMapping("/mailFolderDelete")
    @ResponseBody
    public Object mailFolderDelete(HttpServletRequest request, String emino, String folder) {
        return change(request, emino, store -> ImapClient.deleteFolder(store, folder));
    }

    private static long[] toUids(String uids) {
        if (uids == null || !uids.matches("\\d{1,10}(,\\d{1,10})*")) {
            throw new UserError("메일을 선택해 주세요.");
        }
        long[] ret = Arrays.stream(uids.split(",")).mapToLong(Long::parseLong).toArray();
        if (ret.length > MAX_UIDS) {
            throw new UserError("한 번에 " + MAX_UIDS + "통까지 처리할 수 있습니다.");
        }
        return ret;
    }

    /* ---------- 쓰기 */

    /** 
     * 쓰기. to: 받는 사람을 지정한 새 메일
     * mode: reply 답장, replyall 전체 답장, forward 전달. 원래 메일(emino, folder, uidvalidity, uid)은 화면에서 읽어서 인용한다.
     */
    @GetMapping("/mailForm")
    public String mailForm(HttpServletRequest request, String to, ModelMap modelMap) {
        MailAccountVO account = mailSvc.selectMailAccount(getUserno(request));
        if (account == null) {
            return "mail/MailAccountGuide";
        }
        String sign = Objects.toString(account.getEmisign(), "");
        modelMap.addAttribute("contents", "<p><br></p>" + (sign.isBlank() ? "" : "<p>" + CommonUtil.textToHtml(sign.replace("\r", "")) + "</p>"));
        modelMap.addAttribute("to", to);
        modelMap.addAttribute("account", account);
        return "mail/MailForm";
    }

    /**
     * 보내기. Ajax용
     */
    @PostMapping("/mailSend")
    @ResponseBody
    public String mailSend(HttpServletRequest request, MailVO mailInfo, List<MultipartFile> uploadfile) {
        mailInfo.setUserno(getUserno(request));
        // 요청으로 다른 사람의 파일을 첨부하지 못하도록 새로 만든다.
        mailInfo.setFiles(new ArrayList<FileVO>(new FileUtil().saveAllFiles(uploadfile)));
        mailSvc.sendMail(mailInfo);
        return "OK";
    }

    /**
     * 본인의 메일 계정.
     */
    private MailAccountVO getAccount(HttpServletRequest request, String emino) {
        MailAccountVO account = emino == null ? null : mailSvc.selectMailAccountOne(emino, getUserno(request));
        if (account == null) {
            throw new UserError("메일 계정이 없습니다. 내정보의 메일 계정 설정에서 확인해 주세요.");
        }
        return account;
    }

    private String getUserno(HttpServletRequest request) {
        return request.getSession().getAttribute("userno").toString();
    }
}
