package gu.project;

/**
 * 프로젝트 마일스톤.
 */
public class MilestoneVO {
    private String pmno;
    private String prno;
    private String pmtitle;
    private String pmdate; // 목표일
    private String pmdone; // Y: 달성
    private int taskcnt;
    private int donecnt;

    public String getPmno() {
        return pmno;
    }

    public void setPmno(String pmno) {
        this.pmno = pmno;
    }

    public String getPrno() {
        return prno;
    }

    public void setPrno(String prno) {
        this.prno = prno;
    }

    public String getPmtitle() {
        return pmtitle;
    }

    public void setPmtitle(String pmtitle) {
        this.pmtitle = pmtitle;
    }

    public String getPmdate() {
        return pmdate;
    }

    public void setPmdate(String pmdate) {
        this.pmdate = pmdate;
    }

    public String getPmdone() {
        return pmdone;
    }

    public void setPmdone(String pmdone) {
        this.pmdone = pmdone;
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
