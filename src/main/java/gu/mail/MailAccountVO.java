package gu.mail;

import java.util.Objects;

import jakarta.validation.constraints.Size;

/**
 * 메일 계정.
 */
public class MailAccountVO {
    private String emino;
    @Size(max = 100, message = "IMAP 서버: {max}자 이내로 입력해 주세요.")
    private String emiimap;
    private String emiimapport;
    @Size(max = 100, message = "SMTP 서버: {max}자 이내로 입력해 주세요.")
    private String emismtp;
    private String emismtpport;
    @Size(max = 100, message = "계정: {max}자 이내로 입력해 주세요.")
    private String emiuser;
    private String emipw;        // 암호화한 비밀번호
    private String userno;
    private String usernm;
    @Size(max = 1000, message = "서명: {max}자 이내로 입력해 주세요.")
    private String emisign;        // 서명
    private String emierror;        // Y: 로그인 실패. 새 메일을 확인하지 않는다
    private Long uidvalid;        // 받은 메일함의 UIDVALIDITY
    private Long lastuid;        // 새 메일을 어디까지 확인했는지

    /**
     * 브라우저에 저장한 목록의 구분. 서버나 계정을 바꾸면 이전 목록을 사용하지 않도록 값이 달라진다.
     */
    public String getCacheKey() {
        return emino + "-" + Integer.toHexString(Objects.hash(emiimap, emiuser));
    }

    public String getEmino() {
        return emino;
    }

    public void setEmino(String emino) {
        this.emino = emino;
    }

    public String getEmiimap() {
        return emiimap;
    }

    public void setEmiimap(String emiimap) {
        this.emiimap = emiimap;
    }

    public String getEmiimapport() {
        return emiimapport;
    }

    public void setEmiimapport(String emiimapport) {
        this.emiimapport = emiimapport;
    }

    public String getEmismtp() {
        return emismtp;
    }

    public void setEmismtp(String emismtp) {
        this.emismtp = emismtp;
    }

    public String getEmismtpport() {
        return emismtpport;
    }

    public void setEmismtpport(String emismtpport) {
        this.emismtpport = emismtpport;
    }

    public String getEmiuser() {
        return emiuser;
    }

    public void setEmiuser(String emiuser) {
        this.emiuser = emiuser;
    }

    public String getEmipw() {
        return emipw;
    }

    public void setEmipw(String emipw) {
        this.emipw = emipw;
    }

    public String getUserno() {
        return userno;
    }

    public void setUserno(String userno) {
        this.userno = userno;
    }

    public String getUsernm() {
        return usernm;
    }

    public void setUsernm(String usernm) {
        this.usernm = usernm;
    }

    public String getEmisign() {
        return emisign;
    }

    public void setEmisign(String emisign) {
        this.emisign = emisign;
    }

    public String getEmierror() {
        return emierror;
    }

    public void setEmierror(String emierror) {
        this.emierror = emierror;
    }

    public Long getUidvalid() {
        return uidvalid;
    }

    public void setUidvalid(Long uidvalid) {
        this.uidvalid = uidvalid;
    }

    public Long getLastuid() {
        return lastuid;
    }

    public void setLastuid(Long lastuid) {
        this.lastuid = lastuid;
    }
}
