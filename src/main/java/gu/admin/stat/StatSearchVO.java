package gu.admin.stat;

import java.time.DateTimeException;
import java.time.LocalDate;

/**
 * 통계의 조회 조건.
 */
public class StatSearchVO {
    static final int MAX_DAYS = 366;

    private String from; // 시작일
    private String to; // 종료일
    private String deptno; // 부서. 하위 부서 포함
    private String rstype; // 자원 종류
    private boolean demo; // 데모 데이터 포함

    /**
     * 잘못된 조건을 바로잡는다. 기간이 없으면 defaultFrom부터 오늘까지, 최대 1년.
     */
    public void clean(LocalDate defaultFrom) {
        LocalDate end = parse(to, LocalDate.now());
        LocalDate start = parse(from, defaultFrom);
        if (start.isAfter(end)) {
            LocalDate temp = start;
            start = end;
            end = temp;
        }
        if (start.isBefore(end.minusDays(MAX_DAYS - 1L))) {
            start = end.minusDays(MAX_DAYS - 1L);
        }
        from = start.toString();
        to = end.toString();
        deptno = deptno != null && deptno.matches("\\d{1,9}") ? deptno : null;
        rstype = rstype != null && rstype.matches("[123]") ? rstype : null;
    }

    private static LocalDate parse(String str, LocalDate defaultDate) {
        try {
            return str != null && str.matches("[12]\\d{3}-\\d{2}-\\d{2}") ? LocalDate.parse(str) : defaultDate;
        } catch (DateTimeException ex) {
            return defaultDate;
        }
    }

    public LocalDate fromDate() {
        return LocalDate.parse(from);
    }

    public LocalDate toDate() {
        return LocalDate.parse(to);
    }

    public int getDelayDays() {
        return StatSvc.DELAY_DAYS;
    }

    public int getIdleDays() {
        return StatSvc.IDLE_DAYS;
    }

    public String getFrom() {
        return from;
    }

    public void setFrom(String from) {
        this.from = from;
    }

    public String getTo() {
        return to;
    }

    public void setTo(String to) {
        this.to = to;
    }

    public String getDeptno() {
        return deptno;
    }

    public void setDeptno(String deptno) {
        this.deptno = deptno;
    }

    public String getRstype() {
        return rstype;
    }

    public void setRstype(String rstype) {
        this.rstype = rstype;
    }

    public boolean isDemo() {
        return demo;
    }

    public void setDemo(boolean demo) {
        this.demo = demo;
    }
}
