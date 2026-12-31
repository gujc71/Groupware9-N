package gu.sign;

/**
 * 결재 알림.
 */
public class SignAlertVO {

    private String userno; // 받는 사람
    private String docno; // 문서번호
    private String sltype; // 결재 요청/완료/반려/참조 등
    private String fromno; // 보낸 사람
    private String fromnm; // 보낸 사람명
    private String doctitle; // 문서 제목
    private String insertdate; // 알림일시

    public String getUserno() {
        return userno;
    }

    public void setUserno(String userno) {
        this.userno = userno;
    }

    public String getDocno() {
        return docno;
    }

    public void setDocno(String docno) {
        this.docno = docno;
    }

    public String getSltype() {
        return sltype;
    }

    public void setSltype(String sltype) {
        this.sltype = sltype;
    }

    public String getFromno() {
        return fromno;
    }

    public void setFromno(String fromno) {
        this.fromno = fromno;
    }

    public String getFromnm() {
        return fromnm;
    }

    public void setFromnm(String fromnm) {
        this.fromnm = fromnm;
    }

    public String getDoctitle() {
        return doctitle;
    }

    public void setDoctitle(String doctitle) {
        this.doctitle = doctitle;
    }

    public String getInsertdate() {
        return insertdate;
    }

    public void setInsertdate(String insertdate) {
        this.insertdate = insertdate;
    }
}
