package gu.project;

/**
 * 프로젝트 업무.
 */
public class TaskVO {

    private String ptno;
    private String prno;
    private String pttitle;
    private String ptcontents;
    private String ptstatus; // 1:할 일, 2:진행 중, 3:검토, 4:완료
    private String ptpriority; // 1:낮음, 2:보통, 3:높음
    private String duedate;
    private String managerno;
    private String managernm;
    private String userno;
    private String pmno; // 마일스톤
    private String pmtitle;
    private String planhour; // 예상 시간
    private String usehour; // 투입 시간의 합
    private String prevnos; // 선행 업무(콤마 구분)
    private int waitcnt; // 끝나지 않은 선행 업무 수

    public String getPmno() {
        return pmno;
    }

    public void setPmno(String pmno) {
        this.pmno = pmno;
    }

    public String getPmtitle() {
        return pmtitle;
    }

    public void setPmtitle(String pmtitle) {
        this.pmtitle = pmtitle;
    }

    public String getPlanhour() {
        return planhour;
    }

    public void setPlanhour(String planhour) {
        this.planhour = planhour;
    }

    public String getUsehour() {
        return usehour;
    }

    public void setUsehour(String usehour) {
        this.usehour = usehour;
    }

    public String getPrevnos() {
        return prevnos;
    }

    public void setPrevnos(String prevnos) {
        this.prevnos = prevnos;
    }

    public int getWaitcnt() {
        return waitcnt;
    }

    public void setWaitcnt(int waitcnt) {
        this.waitcnt = waitcnt;
    }

    public String getPtno() {
        return ptno;
    }

    public void setPtno(String ptno) {
        this.ptno = ptno;
    }

    public String getPrno() {
        return prno;
    }

    public void setPrno(String prno) {
        this.prno = prno;
    }

    public String getPttitle() {
        return pttitle;
    }

    public void setPttitle(String pttitle) {
        this.pttitle = pttitle;
    }

    public String getPtcontents() {
        return ptcontents;
    }

    public void setPtcontents(String ptcontents) {
        this.ptcontents = ptcontents;
    }

    public String getPtstatus() {
        return ptstatus;
    }

    public void setPtstatus(String ptstatus) {
        this.ptstatus = ptstatus;
    }

    public String getPtpriority() {
        return ptpriority;
    }

    public void setPtpriority(String ptpriority) {
        this.ptpriority = ptpriority;
    }

    public String getDuedate() {
        return duedate;
    }

    public void setDuedate(String duedate) {
        this.duedate = duedate;
    }

    public String getManagerno() {
        return managerno;
    }

    public void setManagerno(String managerno) {
        this.managerno = managerno;
    }

    public String getManagernm() {
        return managernm;
    }

    public void setManagernm(String managernm) {
        this.managernm = managernm;
    }

    public String getUserno() {
        return userno;
    }

    public void setUserno(String userno) {
        this.userno = userno;
    }

    private String startdate;  // 시작일
    private String parentno;  // 상위 업무
    private String parenttitle;
    private String prtitle;  // 프로젝트명
    private String usernm;  // 등록자
    private String insertdate;
    private int replycnt;
    private int filecnt;
    private int subcnt;  // 하위 업무
    private int subdonecnt;  // 완료한 하위 업무

    public String getStartdate() {
        return startdate;
    }

    public void setStartdate(String startdate) {
        this.startdate = startdate;
    }

    public String getParentno() {
        return parentno;
    }

    public void setParentno(String parentno) {
        this.parentno = parentno;
    }

    public String getParenttitle() {
        return parenttitle;
    }

    public void setParenttitle(String parenttitle) {
        this.parenttitle = parenttitle;
    }

    public String getPrtitle() {
        return prtitle;
    }

    public void setPrtitle(String prtitle) {
        this.prtitle = prtitle;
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

    public int getReplycnt() {
        return replycnt;
    }

    public void setReplycnt(int replycnt) {
        this.replycnt = replycnt;
    }

    public int getFilecnt() {
        return filecnt;
    }

    public void setFilecnt(int filecnt) {
        this.filecnt = filecnt;
    }

    public int getSubcnt() {
        return subcnt;
    }

    public void setSubcnt(int subcnt) {
        this.subcnt = subcnt;
    }

    public int getSubdonecnt() {
        return subdonecnt;
    }

    public void setSubdonecnt(int subdonecnt) {
        this.subdonecnt = subdonecnt;
    }
}
