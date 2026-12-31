package gu.attend;

/**
 * 하루의 출퇴근
 */
public class AttendVO {
    private String userno;
    private String usernm;
    private String deptnm;
    private String awdate;  // 근무일
    private String starttime;  // 출근 시각
    private String endtime;  // 퇴근 시각. 다음 날이면 날짜 포함
    private String startip;
    private String endip;
    private String awmemo;  // 정정 사유
    private String editnm;  // 정정한 사람
    private Integer minutes;  // 근무 시간(분). 휴게시간 제외
    private Integer weekminutes;  // 주간 누계(분)
    private String leave;  // 휴가 종류
    private String holiday;  // 공휴일 이름
    private Integer dayofweek;  // 일요일 1
    private boolean late;  // 지각
    private boolean early;  // 조퇴
    private boolean working;  // 퇴근 기록 없이 근무 중
    private boolean absent;  // 근무일인데 기록이 없음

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

    public String getAwdate() {
        return awdate;
    }

    public void setAwdate(String awdate) {
        this.awdate = awdate;
    }

    public String getStarttime() {
        return starttime;
    }

    public void setStarttime(String starttime) {
        this.starttime = starttime;
    }

    public String getEndtime() {
        return endtime;
    }

    public void setEndtime(String endtime) {
        this.endtime = endtime;
    }

    public String getStartip() {
        return startip;
    }

    public void setStartip(String startip) {
        this.startip = startip;
    }

    public String getEndip() {
        return endip;
    }

    public void setEndip(String endip) {
        this.endip = endip;
    }

    public String getAwmemo() {
        return awmemo;
    }

    public void setAwmemo(String awmemo) {
        this.awmemo = awmemo;
    }

    public String getEditnm() {
        return editnm;
    }

    public void setEditnm(String editnm) {
        this.editnm = editnm;
    }

    public Integer getMinutes() {
        return minutes;
    }

    public void setMinutes(Integer minutes) {
        this.minutes = minutes;
    }

    public Integer getWeekminutes() {
        return weekminutes;
    }

    public void setWeekminutes(Integer weekminutes) {
        this.weekminutes = weekminutes;
    }

    public String getLeave() {
        return leave;
    }

    public void setLeave(String leave) {
        this.leave = leave;
    }

    public String getHoliday() {
        return holiday;
    }

    public void setHoliday(String holiday) {
        this.holiday = holiday;
    }

    public Integer getDayofweek() {
        return dayofweek;
    }

    public void setDayofweek(Integer dayofweek) {
        this.dayofweek = dayofweek;
    }

    public boolean getLate() {
        return late;
    }

    public void setLate(boolean late) {
        this.late = late;
    }

    public boolean getEarly() {
        return early;
    }

    public void setEarly(boolean early) {
        this.early = early;
    }

    public boolean getWorking() {
        return working;
    }

    public void setWorking(boolean working) {
        this.working = working;
    }

    public boolean getAbsent() {
        return absent;
    }

    public void setAbsent(boolean absent) {
        this.absent = absent;
    }
}
