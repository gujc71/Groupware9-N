package gu.etc;

/**
 * 알림.
 */
public class AlertVO {
    private String alno;
    private String userno;
    private String altype;  // 종류
    private String altitle;  // 제목
    private String alurl;  // 열 화면
    private String fromno;
    private String fromnm;
    private String insertdate;

    public String getAlno() {
        return alno;
    }

    public void setAlno(String alno) {
        this.alno = alno;
    }

    public String getUserno() {
        return userno;
    }

    public void setUserno(String userno) {
        this.userno = userno;
    }

    public String getAltype() {
        return altype;
    }

    public void setAltype(String altype) {
        this.altype = altype;
    }

    public String getAltitle() {
        return altitle;
    }

    public void setAltitle(String altitle) {
        this.altitle = altitle;
    }

    public String getAlurl() {
        return alurl;
    }

    public void setAlurl(String alurl) {
        this.alurl = alurl;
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

    public String getInsertdate() {
        return insertdate;
    }

    public void setInsertdate(String insertdate) {
        this.insertdate = insertdate;
    }
}
