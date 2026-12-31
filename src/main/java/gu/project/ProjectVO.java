package gu.project;

/**
 * 프로젝트.
 */
public class ProjectVO {

    private String prno;
    private String prtitle;
    private String prcontents;
    private String prstatus; // 1:기획, 2:진행 중, 3:보류, 4:완료
    private String startdate;
    private String enddate;
    private String userno;
    private String usernm;
    private String members; // 참여자 번호(콤마 구분)
    private String membernms; // 참여자 이름(콤마 구분)
    private String membercnt;
    private int taskcnt;
    private int donecnt;
    private String plno; // 새 프로젝트에 적용할 템플릿

    public String getPlno() {
        return plno;
    }

    public void setPlno(String plno) {
        this.plno = plno;
    }

    public String getPrno() {
        return prno;
    }

    public void setPrno(String prno) {
        this.prno = prno;
    }

    public String getPrtitle() {
        return prtitle;
    }

    public void setPrtitle(String prtitle) {
        this.prtitle = prtitle;
    }

    public String getPrcontents() {
        return prcontents;
    }

    public void setPrcontents(String prcontents) {
        this.prcontents = prcontents;
    }

    public String getPrstatus() {
        return prstatus;
    }

    public void setPrstatus(String prstatus) {
        this.prstatus = prstatus;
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

    public String getMembers() {
        return members;
    }

    public void setMembers(String members) {
        this.members = members;
    }

    public String getMembernms() {
        return membernms;
    }

    public void setMembernms(String membernms) {
        this.membernms = membernms;
    }

    public String getMembercnt() {
        return membercnt;
    }

    public void setMembercnt(String membercnt) {
        this.membercnt = membercnt;
    }

    public int getTaskcnt() {
        return taskcnt;
    }

    public void setTaskcnt(int taskcnt) {
        this.taskcnt = taskcnt;
    }

    public int getDonecnt() {
        return donecnt;
    }

    public void setDonecnt(int donecnt) {
        this.donecnt = donecnt;
    }
}
