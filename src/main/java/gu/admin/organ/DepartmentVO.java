package gu.admin.organ;

import jakarta.validation.constraints.Size;

public class DepartmentVO {

    private String deptno;
    @Size(max = 20, message = "부서명: {max}자 이내로 입력해 주세요.")
    private String deptnm;
    private String parentno;

    public String getDeptno() {
        return deptno;
    }

    public void setDeptno(String deptno) {
        this.deptno = deptno;
    }

    public String getDeptnm() {
        return deptnm;
    }

    public void setDeptnm(String deptnm) {
        this.deptnm = deptnm;
    }

    public String getParentno() {
        return parentno;
    }

    public void setParentno(String parentno) {
        this.parentno = parentno;
    }

    private String deptcd; // 부서 코드
    private String managerno; // 부서장
    private String sortno; // 정렬 순서
    private String useflag; // 사용 여부

    public String getDeptcd() {
        return deptcd;
    }

    public void setDeptcd(String deptcd) {
        this.deptcd = deptcd;
    }

    public String getManagerno() {
        return managerno;
    }

    public void setManagerno(String managerno) {
        this.managerno = managerno;
    }

    public String getSortno() {
        return sortno;
    }

    public void setSortno(String sortno) {
        this.sortno = sortno;
    }

    public String getUseflag() {
        return useflag;
    }

    public void setUseflag(String useflag) {
        this.useflag = useflag;
    }
}
