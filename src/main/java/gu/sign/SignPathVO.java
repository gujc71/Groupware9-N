package gu.sign;

/**
 * 등록된 결재선.
 */
public class SignPathVO {

    private String spno;
    private String sptitle;
    private String spsignpath; // 결재경로문자열
    private String userno;

    public String getSpno() {
        return spno;
    }

    public void setSpno(String spno) {
        this.spno = spno;
    }

    public String getSptitle() {
        return sptitle;
    }

    public void setSptitle(String sptitle) {
        this.sptitle = sptitle;
    }

    public String getSpsignpath() {
        return spsignpath;
    }

    public void setSpsignpath(String spsignpath) {
        this.spsignpath = spsignpath;
    }

    public String getUserno() {
        return userno;
    }

    public void setUserno(String userno) {
        this.userno = userno;
    }

    private String removed; // 결재할 수 없는 계정이라 제외된 사람

    public String getRemoved() {
        return removed;
    }

    public void setRemoved(String removed) {
        this.removed = removed;
    }
}
