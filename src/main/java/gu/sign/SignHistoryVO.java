package gu.sign;

/**
 * 결재 처리 이력.
 */
public class SignHistoryVO {

    private String docno;
    private String userno;
    private String usernm;
    private String shaction; // 상신/승인/반려/취소
    private String shcomment;
    private String insertdate;

    public String getDocno() {
        return docno;
    }

    public void setDocno(String docno) {
        this.docno = docno;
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

    public String getShaction() {
        return shaction;
    }

    public void setShaction(String shaction) {
        this.shaction = shaction;
    }

    public String getShcomment() {
        return shcomment;
    }

    public void setShcomment(String shcomment) {
        this.shcomment = shcomment;
    }

    public String getInsertdate() {
        return insertdate;
    }

    public void setInsertdate(String insertdate) {
        this.insertdate = insertdate;
    }
}
