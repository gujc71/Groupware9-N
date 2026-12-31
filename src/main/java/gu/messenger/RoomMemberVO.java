package gu.messenger;

import java.util.Map;

/**
 * 메신저 대화방 참여자.
 */
public class RoomMemberVO {
    private String userno;
    private String usernm;
    private String deptnm;
    private String userposnm;  // 직위명
    private String photo;
    private int readno;  // 마지막으로 읽은 메시지
    private int joinno;  // 초대될 때의 마지막 메시지
    private String mmrole;  // M이면 방장
    private String alertyn;  // Y:모두, M:멘션만, N:끔. 다른 참여자에게는 보내지 않는다
    private String activeyn;  // N이면 로그인할 수 없는 사람
    private Map<String, Object> status;  // 접속 상태 (PresenceSvc)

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

    public String getDeptnm() {
        return deptnm;
    }

    public void setDeptnm(String deptnm) {
        this.deptnm = deptnm;
    }

    public String getUserposnm() {
        return userposnm;
    }

    public void setUserposnm(String userposnm) {
        this.userposnm = userposnm;
    }

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }

    public int getReadno() {
        return readno;
    }

    public void setReadno(int readno) {
        this.readno = readno;
    }

    public int getJoinno() {
        return joinno;
    }

    public void setJoinno(int joinno) {
        this.joinno = joinno;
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

    public String getActiveyn() {
        return activeyn;
    }

    public void setActiveyn(String activeyn) {
        this.activeyn = activeyn;
    }

    public Map<String, Object> getStatus() {
        return status;
    }

    public void setStatus(Map<String, Object> status) {
        this.status = status;
    }
}
