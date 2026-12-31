package gu.mail;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Objects;

import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import gu.common.CryptoUtil;
import gu.common.UserError;

@Controller 
public class MailAccountCtr {

    private final MailSvc mailSvc;

    public MailAccountCtr(MailSvc mailSvc) {
        this.mailSvc = mailSvc;
    }
    
    static final Logger LOGGER = LoggerFactory.getLogger(MailAccountCtr.class);
    
    /**
     * 메일 계정 설정은 개인 설정의 탭에 있다. 알림에서 이 주소로 이동한다.
     */
    @GetMapping("/mailAccountList")
    public String mailAccountList() {
        return "redirect:/myInfoForm?tab=mail";
    }
    
    /** 
     * 등록, 수정. 계정은 한 사람에 하나만 등록한다.
     */
    @GetMapping("/mailAccountForm")
    public String mailAccountForm(HttpServletRequest request, ModelMap modelMap) {
        MailAccountVO account = mailSvc.selectMailAccount(request.getSession().getAttribute("userno").toString());
        if (account != null) {
            account.setEmipw(null);     // 화면으로 보내지 않는다
            modelMap.addAttribute("mailAccountInfo", account);
        }
        return "mail/MailAccountForm";
    }
    
    /**
     * 저장.
     */
    @PostMapping("/mailAccountSave")
    public String mailAccountSave(HttpServletRequest request, @Valid MailAccountVO mailAccountInfo, ModelMap modelMap) {
        String userno = request.getSession().getAttribute("userno").toString();
        mailAccountInfo.setUserno(userno);

        MailAccountVO before = null;
        if (mailAccountInfo.getEmino() != null && !"".equals(mailAccountInfo.getEmino())) {
            before = mailSvc.selectMailAccountOne(mailAccountInfo.getEmino(), userno);
            if (before == null) {
                return "common/noAuth";
            }
        }
    	
        // 수정할 때 비밀번호를 입력하지 않으면 저장된 비밀번호를 그대로 사용한다. 저장된 비밀번호가 다른 서버로 전송되지 않도록 서버나 계정을 바꾸면 다시 입력해야 한다.
        String emipw = mailAccountInfo.getEmipw();
        if (emipw == null || "".equals(emipw)) {
            if (before == null || !isSameServer(before, mailAccountInfo)) {
                modelMap.addAttribute("msg", "비밀번호를 입력해 주세요.");
                return "common/message";
            }
            emipw = CryptoUtil.decrypt(before.getEmipw());
        }

        checkServer("IMAP", mailAccountInfo.getEmiimap(), mailAccountInfo.getEmiimapport(), "993|143");
        checkServer("SMTP", mailAccountInfo.getEmismtp(), mailAccountInfo.getEmismtpport(), "465|587|25");
        try {
            ImapPool.close(ImapPool.connect(mailAccountInfo, emipw));
        } catch (AuthenticationFailedException ex) {
            LOGGER.warn("mailAccountSave: {}", ex.getMessage());
            throw new UserError("메일 서버에 로그인할 수 없습니다. 계정과 비밀번호를 확인해 주세요. Gmail은 로그인 비밀번호가 아닌 앱 비밀번호를 입력해야 합니다.");
        } catch (MessagingException ex) {
            LOGGER.warn("mailAccountSave: {}", ex.getMessage());
            throw new UserError("메일 서버에 접속할 수 없습니다. IMAP 서버주소와 포트를 확인해 주세요. 암호화(SSL, STARTTLS)를 지원하는 서버만 사용할 수 있습니다.");
        }

        mailAccountInfo.setEmipw(CryptoUtil.encrypt(emipw));
        mailSvc.saveMailAccount(mailAccountInfo);
        
        modelMap.addAttribute("url", "myInfoForm?tab=mail");
        return "common/formClose";
    }

    /**
     * 그룹웨어 서버에서 다른 서비스를 찾아보는 데 쓰지 못하도록 메일의 표준 포트만 허용하고, 서버 자신과 클라우드의 내부 주소(169.254)는 막는다.
     * 사내 메일 서버가 있을 수 있으므로 사설 IP는 막지 않는다.
     */
    private void checkServer(String label, String host, String port, String ports) {
        if (port == null || !port.matches(ports)) {
            throw new UserError(label + " 서버 포트는 " + ports.replace("|", ", ") + " 중에서 입력해 주세요.");
        }
        try {
            if (host == null || host.isBlank()) {       // 빈 주소는 서버 자신을 뜻한다
                throw new UnknownHostException(host);
            }
            for (InetAddress address : InetAddress.getAllByName(host)) {
                if (address.isLoopbackAddress() || address.isAnyLocalAddress() || address.isLinkLocalAddress() || address.isMulticastAddress()) {
                    throw new UserError(label + " 서버주소를 사용할 수 없습니다.");
                }
            }
        } catch (UnknownHostException ex) {
            throw new UserError(label + " 서버주소를 찾을 수 없습니다.");
        }
    }

    private boolean isSameServer(MailAccountVO a, MailAccountVO b) {
        return Objects.equals(a.getEmiimap(), b.getEmiimap()) && Objects.equals(a.getEmismtp(), b.getEmismtp())
                && Objects.equals(a.getEmiimapport(), b.getEmiimapport()) && Objects.equals(a.getEmismtpport(), b.getEmismtpport()) && Objects.equals(a.getEmiuser(), b.getEmiuser());
    }

    /**
     * 삭제.
     */
    @PostMapping("/mailAccountDelete")
    public String mailAccountDelete(HttpServletRequest request, MailAccountVO mailAccountVO, ModelMap modelMap) {

        mailAccountVO.setUserno(request.getSession().getAttribute("userno").toString());
        mailSvc.deleteMailAccount(mailAccountVO);
        
        modelMap.addAttribute("url", "myInfoForm?tab=mail");
        modelMap.addAttribute("deleted", true);
        return "common/formClose";
    }
   
}
