package gu.project;

/**
 * 업무 투입 시간.
 */
public class TaskTimeVO {
    private String ttno;
    private String ptno;
    private String userno;
    private String usernm;
    private String ttdate;
    private String tthour; // 시간. 0.25 단위
    private String ttmemo;

    public String getTtno() {
        return ttno;
    }

    public void setTtno(String ttno) {
        this.ttno = ttno;
    }

    public String getPtno() {
        return ptno;
    }

    public void setPtno(String ptno) {
        this.ptno = ptno;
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

    public String getTtdate() {
        return ttdate;
    }

    public void setTtdate(String ttdate) {
        this.ttdate = ttdate;
    }

    public String getTthour() {
        return tthour;
    }

    public void setTthour(String tthour) {
        this.tthour = tthour;
    }

    public String getTtmemo() {
        return ttmemo;
    }

    public void setTtmemo(String ttmemo) {
        this.ttmemo = ttmemo;
    }
}
