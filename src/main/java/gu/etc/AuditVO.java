package gu.etc;

/**
 * 감사 기록.
 */
public class AuditVO {
    private String auno;
    private String userno;
    private String usernm;  // 당시 이름 또는 입력한 아이디
    private String autype;  // 종류
    private String aucontents;  // 내용
    private String auip;
    private String insertdate;

    public String getAuno() {
        return auno;
    }

    public void setAuno(String auno) {
        this.auno = auno;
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

    public String getAutype() {
        return autype;
    }

    public void setAutype(String autype) {
        this.autype = autype;
    }

    public String getAucontents() {
        return aucontents;
    }

    public void setAucontents(String aucontents) {
        this.aucontents = aucontents;
    }

    public String getAuip() {
        return auip;
    }

    public void setAuip(String auip) {
        this.auip = auip;
    }

    public String getInsertdate() {
        return insertdate;
    }

    public void setInsertdate(String insertdate) {
        this.insertdate = insertdate;
    }
}
