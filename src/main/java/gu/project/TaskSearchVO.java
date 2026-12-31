package gu.project;

import gu.common.SearchVO;

/**
 * 내 업무 검색
 */
public class TaskSearchVO extends SearchVO {
    private String mine;  // M 담당, C 등록
    private String done;  // Y면 완료한 업무도 표시

    public String getMine() {
        return mine;
    }

    public void setMine(String mine) {
        this.mine = mine;
    }

    public String getDone() {
        return done;
    }

    public void setDone(String done) {
        this.done = done;
    }
}
