package gu.sign;

/**
 * 결재문서 수신 부서.
 */
public class SignReceiveVO {

    private String docno; // 문서번호
    private String deptno; // 수신 부서
    private String deptnm; // 부서명
    private String rcstatus; // 0:결재 완료 전, 1:접수 대기, 2:접수, 3:처리 완료, 4:반송
    private String userno; // 처리자
    private String usernm; // 처리자명
    private String rccomment; // 의견
    private String rcdate; // 처리일시

    public String getDocno() {
        return docno;
    }

    public void setDocno(String docno) {
        this.docno = docno;
    }

    public String getDeptno() {
        return deptno;
    }

    public void setDeptno(String deptno) {
        this.deptno = deptno;
    }

    public String getDeptnm() {
        return deptnm;
    }

    public void setDeptnm(String deptnm) {
        this.deptnm = deptnm;
    }

    public String getRcstatus() {
        return rcstatus;
    }

    public void setRcstatus(String rcstatus) {
        this.rcstatus = rcstatus;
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

    public String getRccomment() {
        return rccomment;
    }

    public void setRccomment(String rccomment) {
        this.rccomment = rccomment;
    }

    public String getRcdate() {
        return rcdate;
    }

    public void setRcdate(String rcdate) {
        this.rcdate = rcdate;
    }
}
