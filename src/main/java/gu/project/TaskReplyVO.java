package gu.project;

/**
 * 업무 댓글과 변경 이력
 */
public class TaskReplyVO {
    private String trno;
    private String ptno;
    private String userno;
    private String usernm;
    private String trtype;  // R 댓글, L 변경 이력
    private String trcontents;
    private String insertdate;

    public String getTrno() {
        return trno;
    }

    public void setTrno(String trno) {
        this.trno = trno;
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

    public String getTrtype() {
        return trtype;
    }

    public void setTrtype(String trtype) {
        this.trtype = trtype;
    }

    public String getTrcontents() {
        return trcontents;
    }

    public void setTrcontents(String trcontents) {
        this.trcontents = trcontents;
    }

    public String getInsertdate() {
        return insertdate;
    }

    public void setInsertdate(String insertdate) {
        this.insertdate = insertdate;
    }
}
