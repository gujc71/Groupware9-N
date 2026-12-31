package gu.sign;

/**
 * 부재 기간과 대결자.
 */
public class SignAbsenceVO {

    private String sano; // 번호
    private String userno; // 부재자
    private String usernm; // 부재자명
    private String deputyno; // 대결자
    private String deputynm; // 대결자명
    private String startdate; // 시작일
    private String enddate; // 종료일
    private String reason; // 사유
    private String sastatus; // 예정/적용 중/종료

    public String getSano() {
        return sano;
    }

    public void setSano(String sano) {
        this.sano = sano;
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

    public String getDeputyno() {
        return deputyno;
    }

    public void setDeputyno(String deputyno) {
        this.deputyno = deputyno;
    }

    public String getDeputynm() {
        return deputynm;
    }

    public void setDeputynm(String deputynm) {
        this.deputynm = deputynm;
    }

    public String getStartdate() {
        return startdate;
    }

    public void setStartdate(String startdate) {
        this.startdate = startdate;
    }

    public String getEnddate() {
        return enddate;
    }

    public void setEnddate(String enddate) {
        this.enddate = enddate;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getSastatus() {
        return sastatus;
    }

    public void setSastatus(String sastatus) {
        this.sastatus = sastatus;
    }
}
