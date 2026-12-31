package gu.project;

/**
 * 프로젝트 템플릿.
 */
public class TemplateVO {
    private String plno;
    private String pltitle;
    private String pldata; // TemplateData의 JSON
    private int taskcnt;
    private String shareyn; // Y: 모두 사용, N: 등록자만
    private String userno;
    private String usernm;
    private String insertdate;

    public String getPlno() {
        return plno;
    }

    public void setPlno(String plno) {
        this.plno = plno;
    }

    public String getPltitle() {
        return pltitle;
    }

    public void setPltitle(String pltitle) {
        this.pltitle = pltitle;
    }

    public String getPldata() {
        return pldata;
    }

    public void setPldata(String pldata) {
        this.pldata = pldata;
    }

    public int getTaskcnt() {
        return taskcnt;
    }

    public void setTaskcnt(int taskcnt) {
        this.taskcnt = taskcnt;
    }

    public String getShareyn() {
        return shareyn;
    }

    public void setShareyn(String shareyn) {
        this.shareyn = shareyn;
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

    public String getInsertdate() {
        return insertdate;
    }

    public void setInsertdate(String insertdate) {
        this.insertdate = insertdate;
    }
}
