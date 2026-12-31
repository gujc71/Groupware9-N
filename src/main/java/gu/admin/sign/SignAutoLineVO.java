package gu.admin.sign;

/**
 * 양식별 자동 결재선의 한 줄.
 */
public class SignAutoLineVO {

    private String dtno; // 양식번호
    private String alseq; // 순서
    private String altarget; // D:소속 부서장, P:상위 부서장, T:최상위 부서장, U:지정 사용자
    private String userno; // 지정 사용자
    private String usernm; // 지정 사용자명
    private String sstype; // 결재종류
    private String minamount; // 청구 금액이 이 값 이상일 때만
    private String maxpos; // 기안자의 직위가 이 값 이하일 때만

    public String getDtno() {
        return dtno;
    }

    public void setDtno(String dtno) {
        this.dtno = dtno;
    }

    public String getAlseq() {
        return alseq;
    }

    public void setAlseq(String alseq) {
        this.alseq = alseq;
    }

    public String getAltarget() {
        return altarget;
    }

    public void setAltarget(String altarget) {
        this.altarget = altarget;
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

    public String getSstype() {
        return sstype;
    }

    public void setSstype(String sstype) {
        this.sstype = sstype;
    }

    public String getMinamount() {
        return minamount;
    }

    public void setMinamount(String minamount) {
        this.minamount = minamount;
    }

    public String getMaxpos() {
        return maxpos;
    }

    public void setMaxpos(String maxpos) {
        this.maxpos = maxpos;
    }
}
