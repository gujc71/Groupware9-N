package gu.attend;

/**
 * 연차 사용과 조정
 */
public class LeaveVO {
    private String alno;
    private String userno;
    private Integer alyear;
    private String altype;  // G 조정, U 사용
    private String aldays;  // 일수. 부여는 +, 사용은 -
    private String startdate;
    private String enddate;
    private String docno;
    private String alreason;
    private String adminnm;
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

    public Integer getAlyear() {
        return alyear;
    }

    public void setAlyear(Integer alyear) {
        this.alyear = alyear;
    }

    public String getAltype() {
        return altype;
    }

    public void setAltype(String altype) {
        this.altype = altype;
    }

    public String getAldays() {
        return aldays;
    }

    public void setAldays(String aldays) {
        this.aldays = aldays;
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

    public String getDocno() {
        return docno;
    }

    public void setDocno(String docno) {
        this.docno = docno;
    }

    public String getAlreason() {
        return alreason;
    }

    public void setAlreason(String alreason) {
        this.alreason = alreason;
    }

    public String getAdminnm() {
        return adminnm;
    }

    public void setAdminnm(String adminnm) {
        this.adminnm = adminnm;
    }

    public String getInsertdate() {
        return insertdate;
    }

    public void setInsertdate(String insertdate) {
        this.insertdate = insertdate;
    }
}
