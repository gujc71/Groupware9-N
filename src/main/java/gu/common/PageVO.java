package gu.common;

import gu.member.UserConfig;

public class PageVO {
    private Integer displayRowCount;                // 출력할 데이터 개수. 없으면 개인 설정이나 화면의 기본값
    private int defaultRows = 10;                   // 화면의 기본값
    private Integer rowStart;                       // 시작행번호
    private Integer rowEnd;                         // 종료행 번호
    private Integer totPage;                        // 전체 페이수
    private Integer totRow = 0;                     // 전체 데이터 수
    private Integer page;                           // 현재 페이지
    private Integer pageStart;                      // 시작페이지
    private Integer pageEnd;                        // 종료페이지

    /**
     * 전체 데이터 개수(total)를 이용하여 페이지수 계산. 
     */
    public void pageCalculate(Integer total) {
        if (displayRowCount == null) {
            UserConfig my = UserConfig.current();
            displayRowCount = my == null || my.getRows() == null ? defaultRows : my.getRows();
        }
        totRow  = total;
        totPage    = (int) ( total / displayRowCount );
        
        if ( total % displayRowCount > 0 ) {
            totPage++;
        }

        page = Math.max(1, Math.min(getPage(), totPage));      // 삭제 등으로 없어진 페이지면 마지막 페이지

        // 현재 페이지를 가운데에 두고 9개까지 표시
        pageStart = Math.max(1, Math.min(page - 4, totPage - 8));
        pageEnd = Math.min(pageStart + 8, totPage);
        
        rowStart = ((page - 1) * displayRowCount) + 1 ;
        rowEnd   = rowStart + displayRowCount - 1;
    } 
    

    /**
     * 현재 페이지 번호. 
     */
    public Integer getPage() {
        if (page == null || page < 1) {
            page = 1;
        }
        
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getRowStart() {
        return rowStart;
    }

    public void setRowStart(Integer rowStart) {
        this.rowStart = rowStart;
    }

    public Integer getRowEnd() {
        return rowEnd;
    }

    public void setRowEnd(Integer rowEnd) {
        this.rowEnd = rowEnd;
    }

    public Integer getDisplayRowCount() {
        return displayRowCount == null ? defaultRows : displayRowCount;
    }

    /**
     * 화면의 기본값을 바꾼다. 사용자가 개인 설정에서 줄 수를 정했으면 그 값을 사용한다. (요청 파라미터로 바꿀 수 없도록 set으로 시작하지 않는다)
     */
    public void defaultRows(int rows) {
        defaultRows = rows;
    }

    /**
     * 요청 파라미터로도 지정될 수 있으므로 1 ~ 100으로 제한한다.
     */
    public void setDisplayRowCount(Integer displayRowCount) {
        this.displayRowCount = displayRowCount == null ? null : Integer.valueOf(Math.max(1, Math.min(displayRowCount, 100)));
    }

    public Integer getTotPage() {
        return totPage;
    }

    public void setTotPage(Integer totPage) {
        this.totPage = totPage;
    }

    public Integer getTotRow() {
        return totRow;
    }

    public void setTotRow(Integer totRow) {
        this.totRow = totRow;
    }

    public Integer getPageStart() {
        return pageStart;
    }

    public void setPageStart(Integer pageStart) {
        this.pageStart = pageStart;
    }

    public Integer getPageEnd() {
        return pageEnd;
    }

    public void setPageEnd(Integer pageEnd) {
        this.pageEnd = pageEnd;
    }


    
}


