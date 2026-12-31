package gu.reserve;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 자원 예약
 */
public class ReserveVO {
    private String rvno;
    private String rsno;
    private String rsname;
    private String userno;
    private String usernm;
    private String deptnm;
    private String ssno;  // 함께 등록한 일정
    private String rvstart;  // 시작 yyyy-MM-ddTHH:mm
    private String rvend;
    @NotBlank(message = "용도를 입력해 주세요.")
    @Size(max = 100, message = "용도: {max}자 이내로 입력해 주세요.")
    private String rvpurpose;
    private double left;  // 시간표에서의 위치(%)
    private double width;

    public String getRvno() {
        return rvno;
    }

    public void setRvno(String rvno) {
        this.rvno = rvno;
    }

    public String getRsno() {
        return rsno;
    }

    public void setRsno(String rsno) {
        this.rsno = rsno;
    }

    public String getRsname() {
        return rsname;
    }

    public void setRsname(String rsname) {
        this.rsname = rsname;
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

    public String getDeptnm() {
        return deptnm;
    }

    public void setDeptnm(String deptnm) {
        this.deptnm = deptnm;
    }

    public String getSsno() {
        return ssno;
    }

    public void setSsno(String ssno) {
        this.ssno = ssno;
    }

    public String getRvstart() {
        return rvstart;
    }

    public void setRvstart(String rvstart) {
        this.rvstart = rvstart;
    }

    public String getRvend() {
        return rvend;
    }

    public void setRvend(String rvend) {
        this.rvend = rvend;
    }

    public String getRvpurpose() {
        return rvpurpose;
    }

    public void setRvpurpose(String rvpurpose) {
        this.rvpurpose = rvpurpose;
    }

    public double getLeft() {
        return left;
    }

    public void setLeft(double left) {
        this.left = left;
    }

    public double getWidth() {
        return width;
    }

    public void setWidth(double width) {
        this.width = width;
    }
}
