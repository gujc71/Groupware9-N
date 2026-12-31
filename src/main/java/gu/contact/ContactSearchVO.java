package gu.contact;

import gu.common.SearchVO;

/**
 * 주소록 검색
 */
public class ContactSearchVO extends SearchVO {
    private String acshare;  // 공유 범위
    private String actag;  // 태그

    public String getAcshare() {
        return acshare;
    }

    public void setAcshare(String acshare) {
        this.acshare = acshare;
    }

    public String getActag() {
        return actag;
    }

    public void setActag(String actag) {
        this.actag = actag;
    }
}
