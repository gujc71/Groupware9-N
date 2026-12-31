package gu.messenger;

/**
 * 메신저 대화방. 목록에서는 보는 사람을 기준으로 한다.
 */
public class RoomVO {
    private String mrno;
    private String mrtype;  // 1:1대1 대화, 2:그룹, 3:나와의 대화
    private String mrtitle;
    private String userno;  // 만든 사람
    private String srctype;  // D:부서, P:프로젝트. 참여자를 자동으로 맞춘다
    private String srcno;
    private String inviteyn;  // N이면 방장만 초대
    private Integer noticeno;  // 공지로 고정한 메시지
    private String lastmsg;
    private String lastdate;
    private int lastno;
    private int unread;
    private int mention;  // 읽지 않은 멘션
    private int membercnt;
    private int readno;
    private String mmrole;  // M이면 방장
    private String alertyn;  // Y:모두, M:멘션만, N:끔
    private String pinyn;
    private String otherno;  // 1대1 대화의 상대
    private String photo;
    private String activeyn;  // N이면 상대가 퇴사 등으로 로그인할 수 없다

    public String getMrno() {
        return mrno;
    }

    public void setMrno(String mrno) {
        this.mrno = mrno;
    }

    public String getMrtype() {
        return mrtype;
    }

    public void setMrtype(String mrtype) {
        this.mrtype = mrtype;
    }

    public String getMrtitle() {
        return mrtitle;
    }

    public void setMrtitle(String mrtitle) {
        this.mrtitle = mrtitle;
    }

    public String getUserno() {
        return userno;
    }

    public void setUserno(String userno) {
        this.userno = userno;
    }

    public String getSrctype() {
        return srctype;
    }

    public void setSrctype(String srctype) {
        this.srctype = srctype;
    }

    public String getSrcno() {
        return srcno;
    }

    public void setSrcno(String srcno) {
        this.srcno = srcno;
    }

    public String getInviteyn() {
        return inviteyn;
    }

    public void setInviteyn(String inviteyn) {
        this.inviteyn = inviteyn;
    }

    public Integer getNoticeno() {
        return noticeno;
    }

    public void setNoticeno(Integer noticeno) {
        this.noticeno = noticeno;
    }

    public String getLastmsg() {
        return lastmsg;
    }

    public void setLastmsg(String lastmsg) {
        this.lastmsg = lastmsg;
    }

    public String getLastdate() {
        return lastdate;
    }

    public void setLastdate(String lastdate) {
        this.lastdate = lastdate;
    }

    public int getLastno() {
        return lastno;
    }

    public void setLastno(int lastno) {
        this.lastno = lastno;
    }

    public int getUnread() {
        return unread;
    }

    public void setUnread(int unread) {
        this.unread = unread;
    }

    public int getMention() {
        return mention;
    }

    public void setMention(int mention) {
        this.mention = mention;
    }

    public int getMembercnt() {
        return membercnt;
    }

    public void setMembercnt(int membercnt) {
        this.membercnt = membercnt;
    }

    public int getReadno() {
        return readno;
    }

    public void setReadno(int readno) {
        this.readno = readno;
    }

    public String getMmrole() {
        return mmrole;
    }

    public void setMmrole(String mmrole) {
        this.mmrole = mmrole;
    }

    public String getAlertyn() {
        return alertyn;
    }

    public void setAlertyn(String alertyn) {
        this.alertyn = alertyn;
    }

    public String getPinyn() {
        return pinyn;
    }

    public void setPinyn(String pinyn) {
        this.pinyn = pinyn;
    }

    public String getOtherno() {
        return otherno;
    }

    public void setOtherno(String otherno) {
        this.otherno = otherno;
    }

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }

    public String getActiveyn() {
        return activeyn;
    }

    public void setActiveyn(String activeyn) {
        this.activeyn = activeyn;
    }
}
