package gu.schedule;

/**
 * 공휴일과 기념일
 */
public class HolidayVO {
    private String shno;
    private String shtitle;  // 이름
    private Integer shyear;  // 해당 연도만. 없으면 매년
    private Integer shmonth;
    private Integer shdate;
    private String shcolor;  // RED면 쉬는 날

    public String getShno() {
        return shno;
    }

    public void setShno(String shno) {
        this.shno = shno;
    }

    public String getShtitle() {
        return shtitle;
    }

    public void setShtitle(String shtitle) {
        this.shtitle = shtitle;
    }

    public Integer getShyear() {
        return shyear;
    }

    public void setShyear(Integer shyear) {
        this.shyear = shyear;
    }

    public Integer getShmonth() {
        return shmonth;
    }

    public void setShmonth(Integer shmonth) {
        this.shmonth = shmonth;
    }

    public Integer getShdate() {
        return shdate;
    }

    public void setShdate(Integer shdate) {
        this.shdate = shdate;
    }

    public String getShcolor() {
        return shcolor;
    }

    public void setShcolor(String shcolor) {
        this.shcolor = shcolor;
    }
}
