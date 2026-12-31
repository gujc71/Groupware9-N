package gu.sign;

import java.util.Arrays;

import gu.common.SearchVO;

/**
 * 결재 문서 목록의 검색 조건.
 */
public class SignSearchVO extends SearchVO {

    private String fromdate; // 기간 시작일
    private String todate; // 기간 종료일
    private String searchDtno; // 양식
    private String searchStatus; // 문서상태. D는 삭제된 문서(관리자)
    private String searchDept; // 기안 부서명
    private String searchField; // 입력항목ID. 양식을 지정했을 때만 사용
    private String searchValue; // 입력항목의 값 또는 시작값
    private String searchValue2; // 입력항목의 끝값
    private String fieldKind; // 입력항목의 검색 방법(SignFields.searchKind). null이면 검색하지 않는다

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

    public String getSearchDtno() {
        return searchDtno;
    }

    public void setSearchDtno(String searchDtno) {
        this.searchDtno = searchDtno;
    }

    public String getSearchStatus() {
        return searchStatus;
    }

    public void setSearchStatus(String searchStatus) {
        this.searchStatus = searchStatus;
    }

    public String getSearchDept() {
        return searchDept;
    }

    public void setSearchDept(String searchDept) {
        this.searchDept = searchDept;
    }

    public String getSearchField() {
        return searchField;
    }

    public void setSearchField(String searchField) {
        this.searchField = searchField;
    }

    public String getSearchValue() {
        return searchValue;
    }

    public void setSearchValue(String searchValue) {
        this.searchValue = searchValue;
    }

    public String getSearchValue2() {
        return searchValue2;
    }

    public void setSearchValue2(String searchValue2) {
        this.searchValue2 = searchValue2;
    }

    public String getFieldKind() {
        return fieldKind;
    }

    /**
     * 본문을 검색할 때는 입력항목도 함께 검색한다.
     */
    public boolean isSearchContents() {
        return Arrays.asList(getSearchTypeArr()).contains("doccontents");
    }

    /**
     * 입력항목 검색 조건 확인. kind에 맞지 않는 값은 조건에서 뺀다.
     */
    void cleanField(String kind) {
        if ("N".equals(kind)) {
            searchValue = cleanNumber(searchValue);
            searchValue2 = cleanNumber(searchValue2);
        } else if ("D".equals(kind)) {
            searchValue = cleanDate(searchValue);
            searchValue2 = cleanDate(searchValue2);
        } else {
            searchValue2 = null;
        }
        boolean blank = (searchValue == null || "".equals(searchValue)) && (searchValue2 == null || "".equals(searchValue2));
        fieldKind = blank ? null : kind;
    }

    private String cleanNumber(String number) {
        String str = number == null ? "" : number.replaceAll("[,\\s]", "");
        return str.matches("-?\\d{1,15}(\\.\\d{1,4})?") ? str : null;
    }

    /**
     * 날짜 형식이 아니면 조건에서 뺀다. (잘못된 날짜는 DB 오류가 된다)
     */
    public void clean() {
        fromdate = cleanDate(fromdate);
        todate = cleanDate(todate);
        if (searchDtno != null && !searchDtno.matches("\\d{1,9}")) {
            searchDtno = null;
        }
    }

    private String cleanDate(String date) {
        return SignSvc.toDate(date) == null ? null : date;
    }
}
