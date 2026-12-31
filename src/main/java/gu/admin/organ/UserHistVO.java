package gu.admin.organ;

/**
 * 인사 변경 이력.
 */
public class UserHistVO {
    private String userno;
    private String uhtype;  // 항목
    private String uhbefore;
    private String uhafter;
    private String adminno;
    private String adminnm;
    private String insertdate;

    public String getUserno() {
        return userno;
    }

    public void setUserno(String userno) {
        this.userno = userno;
    }

    public String getUhtype() {
        return uhtype;
    }

    public void setUhtype(String uhtype) {
        this.uhtype = uhtype;
    }

    public String getUhbefore() {
        return uhbefore;
    }

    public void setUhbefore(String uhbefore) {
        this.uhbefore = uhbefore;
    }

    public String getUhafter() {
        return uhafter;
    }

    public void setUhafter(String uhafter) {
        this.uhafter = uhafter;
    }

    public String getAdminno() {
        return adminno;
    }

    public void setAdminno(String adminno) {
        this.adminno = adminno;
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
