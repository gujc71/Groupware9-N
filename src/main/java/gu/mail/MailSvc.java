package gu.mail;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import gu.common.CryptoUtil;
import gu.common.FileDownloadCtr;
import gu.common.FileUtil;
import gu.common.FileVO;
import gu.common.UserError;
import gu.etc.EtcSvc;

/**
 * 메일 계정과 보내기. 받은 메일과 보낸 메일은 메일 서버에만 있다. (ImapClient)
 */
@Service
public class MailSvc {
    static final Logger LOGGER = LoggerFactory.getLogger(MailSvc.class);
    static final int MAX_LENGTH = 150;     // 제목, 메일 주소
    static final long MAX_FILESIZE = 25L * 1024 * 1024;
    // 본문에 넣은 사내 이미지
    private static final Pattern IMAGE = Pattern.compile("(<img[^>]*?src=\")[^\"]*?fileDownload\\?[^\"]*?downname=(\\d[\\w]{5,30})[^\"]*\"");
    private static final Pattern MESSAGEID = Pattern.compile("<[\\x21-\\x7e&&[^<>]]{1,250}>");

    private final MailAccountMapper mailAccountMapper;    
    private final EtcSvc etcSvc;
    private final ImapPool imapPool;

    public MailSvc(MailAccountMapper mailAccountMapper, EtcSvc etcSvc, ImapPool imapPool) {
        this.mailAccountMapper = mailAccountMapper;
        this.etcSvc = etcSvc;
        this.imapPool = imapPool;
    }

    /* ---------- 보내기 */

    /**
     * 메일을 보낸다. 사용자가 고칠 수 있는 오류는 UserError로 알린다. 첨부파일은 보낸 뒤에 지운다.
     */
    public void sendMail(MailVO param) {
        try {
            MailAccountVO account = check(param);
            try {
                send(param, account);
            } catch (MessagingException | RuntimeException ex) {
                LOGGER.error("sendMail", ex);
                throw new UserError("메일을 보내지 못했습니다. 받는 사람 주소와 메일 계정 정보를 확인해 주세요.");
            }
        } finally {
            for (FileVO file : param.getFiles()) {
                if (!FileUtil.getFile(file.getRealname()).delete()) {
                    LOGGER.warn("sendMail: {}", file.getRealname());
                }
            }
        }
    }

    /**
     * 입력값을 확인하고 보내는 계정을 반환한다.
     */
    private MailAccountVO check(MailVO param) {
        if (param.getEmsubject() != null && param.getEmsubject().length() > MAX_LENGTH) {
            throw new UserError("제목은 " + MAX_LENGTH + "자 이내로 입력해 주세요.");
        }
        if (splitAddress(param.getStrTo()).isEmpty()) {
            throw new UserError("받는 사람을 입력해 주세요.");
        }
        splitAddress(param.getStrCc());
        splitAddress(param.getStrBcc());
        // 메일 헤더에 그대로 들어가므로 형식이 다르면 사용하지 않는다
        if (param.getInreplyto() != null && !MESSAGEID.matcher(param.getInreplyto()).matches()) {
            param.setInreplyto(null);
        }

        MailAccountVO account = hasText(param.getEmino()) ? selectMailAccountOne(param.getEmino(), param.getUserno()) : null;
        if (account == null) {
            throw new UserError("보내는 메일 계정을 선택해 주세요.");
        }
        long size = param.getFiles().stream().mapToLong(FileVO::getFilesize).sum();
        if (size > MAX_FILESIZE) {
            throw new UserError("첨부파일은 모두 합쳐서 " + MAX_FILESIZE / 1024 / 1024 + "MB까지 보낼 수 있습니다.");
        }
        return account;
    }

    /**
     * 메일 발송. 본문에 넣은 사내 이미지는 받는 사람이 볼 수 있도록 메일에 포함한다.
     */
    private void send(MailVO param, MailAccountVO account) throws MessagingException {
        List<File> images = new ArrayList<File>();
        String contents = Objects.toString(param.getEmcontents(), "");
        String html = IMAGE.matcher(contents).replaceAll(m -> {
            File image = FileUtil.getFile(m.group(2));
            // 다른 사람의 첨부파일을 이미지로 넣어서 가져가지 못하도록 확인한다.
            if (!image.isFile() || !FileDownloadCtr.isImage(image) || Boolean.FALSE.equals(etcSvc.selectFileAuth(m.group(2), param.getUserno()))) {
                return Matcher.quoteReplacement(m.group());
            }
            if (!images.contains(image)) {
                images.add(image);
            }
            return Matcher.quoteReplacement(m.group(1) + "cid:" + image.getName() + "@groupware\"");
        });
        MailSender sender = new MailSender(account.getEmismtp(), account.getEmismtpport(), account.getEmiuser(), account.getUsernm(), CryptoUtil.decrypt(account.getEmipw()));
        MimeMessage sent = sender.send(splitAddress(param.getStrTo()), splitAddress(param.getStrCc()), splitAddress(param.getStrBcc()),
                param.getEmsubject(), html, param.getFiles(), images, param.getInreplyto());

        // 보낸 뒤의 오류를 발송 실패로 알리면 다시 보내게 되므로 기록만 한다
        try {
            if (!account.getEmismtp().toLowerCase().matches(".*\\.(gmail|google|googlemail)\\.com")) {      // Gmail은 자동으로 저장한다
                imapPool.run(account, store -> {
                    ImapClient.appendSent(store, sent);
                    return null;
                });
            }
        } catch (MessagingException | IOException | RuntimeException ex) {
            LOGGER.warn("appendSent: emino={}", account.getEmino(), ex);
        }
    }

    /**
     * 받는 사람 등을 주소 하나씩으로 나눈다. 세미콜론과 콤마로 구분하고, "이름 <주소>" 형식도 사용할 수 있다.
     */
    static List<String> splitAddress(String str) {
        List<String> ret = new ArrayList<String>();
        if (str == null || str.isBlank()) {
            return ret;
        }
        for (String part : str.split("[;,](?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")) {        // 따옴표 안의 콤마는 이름이다
            String address = part.trim();
            if ("".equals(address)) {
                continue;
            }
            if (address.length() > MAX_LENGTH) {
                throw new UserError("메일 주소가 너무 깁니다. 여러 명은 세미콜론(;)으로 구분해 주세요.");
            }
            try {
                new InternetAddress(address).validate();
            } catch (AddressException ex) {
                throw new UserError("메일 주소를 확인해 주세요: " + address);
            }
            ret.add(address);
        }
        return ret;
    }

    private static boolean hasText(String str) {
        return str != null && !str.isBlank();
    }

    /* ---------- 메일 계정. 비밀번호는 암호화된 상태이므로 사용할 때 CryptoUtil.decrypt로 푼다 */

    /**
     * 사용자의 메일 계정. 등록하지 않았으면 null
     */
    public MailAccountVO selectMailAccount(String userno) {
        return mailAccountMapper.selectMailAccount(userno);
    }

    public MailAccountVO selectMailAccountOne(String emino, String userno) {
        return mailAccountMapper.selectMailAccountOne(Map.of("emino", emino, "userno", userno));
    }

    /**
     * 새 메일을 확인할 계정. 로그인에 실패한 계정은 제외한다.
     */
    public List<MailAccountVO> selectMailWatchList() {
        return mailAccountMapper.selectMailWatchList();
    }

    /**
     * 받은 메일함을 확인한 결과 저장. 다른 서버나 화면에서 이미 확인했으면 false
     */
    public boolean updateMailCheck(String emino, long uidvalid, long lastuid, int unread) {
        Map<String, Object> param = Map.of("emino", emino, "uidvalid", uidvalid, "lastuid", lastuid, "unread", unread);
        boolean ret = mailAccountMapper.updateMailLast(param) > 0;
        mailAccountMapper.updateMailUnread(param);
        return ret;
    }

    public void saveMailAccount(MailAccountVO param) {
        if (hasText(param.getEmino())) {
            mailAccountMapper.updateMailAccount(param);
        } else if (mailAccountMapper.insertMailAccount(param) == 0) {
            throw new UserError("메일 계정은 하나만 등록할 수 있습니다. 다른 계정을 쓰려면 등록한 계정을 수정해 주세요.");
        }
    }

    public void deleteMailAccount(MailAccountVO param) {
        mailAccountMapper.deleteMailAccount(param);
    }
}
