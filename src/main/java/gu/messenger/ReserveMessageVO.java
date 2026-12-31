package gu.messenger;

/**
 * 예약 발송.
 */
public class ReserveMessageVO {
    private Integer rvno;
    private String mrno;
    private String userno;
    private String rvcontents;
    private String senddate;  // yyyy-MM-ddTHH:mm
    private String rvstatus;  // W:대기, P:보내는 중, F:실패
    private String rverror;
    private String mrtitle;

    public Integer getRvno() {
        return rvno;
    }

    public void setRvno(Integer rvno) {
        this.rvno = rvno;
    }

    public String getMrno() {
        return mrno;
    }

    public void setMrno(String mrno) {
        this.mrno = mrno;
    }

    public String getUserno() {
        return userno;
    }

    public void setUserno(String userno) {
        this.userno = userno;
    }

    public String getRvcontents() {
        return rvcontents;
    }

    public void setRvcontents(String rvcontents) {
        this.rvcontents = rvcontents;
    }

    public String getSenddate() {
        return senddate;
    }

    public void setSenddate(String senddate) {
        this.senddate = senddate;
    }

    public String getRvstatus() {
        return rvstatus;
    }

    public void setRvstatus(String rvstatus) {
        this.rvstatus = rvstatus;
    }

    public String getRverror() {
        return rverror;
    }

    public void setRverror(String rverror) {
        this.rverror = rverror;
    }

    public String getMrtitle() {
        return mrtitle;
    }

    public void setMrtitle(String mrtitle) {
        this.mrtitle = mrtitle;
    }
}
