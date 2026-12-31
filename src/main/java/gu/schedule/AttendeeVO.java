package gu.schedule;

/**
 * 일정 참석자
 */
public class AttendeeVO {
    private String ssno;
    private String userno;
    private String usernm;
    private String deptnm;
    private String sastatus;  // 0 미응답, 1 수락, 2 거절

    public String getSsno() {
        return ssno;
    }

    public void setSsno(String ssno) {
        this.ssno = ssno;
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

    public String getDeptnm() {
        return deptnm;
    }

    public void setDeptnm(String deptnm) {
        this.deptnm = deptnm;
    }

    public String getSastatus() {
        return sastatus;
    }

    public void setSastatus(String sastatus) {
        this.sastatus = sastatus;
    }
}
