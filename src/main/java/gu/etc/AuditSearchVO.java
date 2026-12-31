package gu.etc;

import gu.common.SearchVO;

/**
 * 감사 기록 검색. searchExt1은 종류, searchKeyword는 이름과 내용
 */
public class AuditSearchVO extends SearchVO {
    private String fromdate;
    private String todate;

    public String getFromdate() {
        return fromdate;
    }

    public void setFromdate(String fromdate) {
        this.fromdate = fromdate;
    }

    public String getTodate() {
        return todate;
    }

    public void setTodate(String todate) {
        this.todate = todate;
    }
}
