package gu.messenger;

/**
 * 메시지 검색, 파일 모아보기, 책갈피의 조건.
 */
public class MessageSearchVO {
    private String userno;
    private String kind;  // M:책갈피, I:사진, F:파일, L:링크. 없으면 검색
    private String keyword;
    private String mrno;
    private String sender;
    private String fromdate;
    private String todate;
    private Integer before;  // 이 번호보다 오래된 메시지

    public String getUserno() {
        return userno;
    }

    public void setUserno(String userno) {
        this.userno = userno;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public String getMrno() {
        return mrno;
    }

    public void setMrno(String mrno) {
        this.mrno = mrno;
    }

    public String getSender() {
        return sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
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

    public Integer getBefore() {
        return before;
    }

    public void setBefore(Integer before) {
        this.before = before;
    }
}
