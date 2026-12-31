package gu.board;

import gu.common.SearchVO;

public class BoardSearchVO extends SearchVO {

    private String bgno;                       // 게시판 그룹
    
    public String getBgno() {
        return bgno;
    }

    public void setBgno(String bgno) {
        this.bgno = bgno;
    }
}
