package gu.messenger;

/**
 * 메시지 열람 신청.
 */
public class AuditRequestVO {
    private Integer rqno;
    private String userno;  // 신청한 관리자
    private String usernm;
    private String targetno;  // 대상 직원
    private String targetnm;
    private String fromdate;
    private String todate;
    private String rqkeyword;
    private String rqreason;
    private String rqstatus;  // W:대기, A:승인, R:반려, E:기간 만료
    private String approvernm;
    private String approvedate;
    private String insertdate;
    private int offset;
    private int limit;

    public Integer getRqno() {
        return rqno;
    }

    public void setRqno(Integer rqno) {
        this.rqno = rqno;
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

    public String getTargetno() {
        return targetno;
    }

    public void setTargetno(String targetno) {
        this.targetno = targetno;
    }

    public String getTargetnm() {
        return targetnm;
    }

    public void setTargetnm(String targetnm) {
        this.targetnm = targetnm;
    }

    public String getFromdate() {
        return fromdate;
    }

    public void setFromdate(String fromdate) {
        this.fromdate = fromdate;
    }

    public String getTodate() {
        return todate;
    }

    public void setTodate(String todate) {
        this.todate = todate;
    }

    public String getRqkeyword() {
        return rqkeyword;
    }

    public void setRqkeyword(String rqkeyword) {
        this.rqkeyword = rqkeyword;
    }

    public String getRqreason() {
        return rqreason;
    }

    public void setRqreason(String rqreason) {
        this.rqreason = rqreason;
    }

    public String getRqstatus() {
        return rqstatus;
    }

    public void setRqstatus(String rqstatus) {
        this.rqstatus = rqstatus;
    }

    public String getApprovernm() {
        return approvernm;
    }

    public void setApprovernm(String approvernm) {
        this.approvernm = approvernm;
    }

    public String getApprovedate() {
        return approvedate;
    }

    public void setApprovedate(String approvedate) {
        this.approvedate = approvedate;
    }

    public String getInsertdate() {
        return insertdate;
    }

    public void setInsertdate(String insertdate) {
        this.insertdate = insertdate;
    }

    public int getOffset() {
        return offset;
    }

    public void setOffset(int offset) {
        this.offset = offset;
    }

    public int getLimit() {
        return limit;
    }

    public void setLimit(int limit) {
        this.limit = limit;
    }
}
