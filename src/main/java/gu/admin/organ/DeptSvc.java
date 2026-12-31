package gu.admin.organ;

import java.util.List;

import org.springframework.stereotype.Service;

import gu.common.TtlCache;

@Service
public class DeptSvc {

    private final DeptMapper deptMapper;

    public DeptSvc(DeptMapper deptMapper) {
        this.deptMapper = deptMapper;
    }    

    private final TtlCache<String, List<?>> cache = new TtlCache<String, List<?>>(600);
        
    public List<?> selectDeptList() {
        return cache.get("all", () -> deptMapper.selectDeptList());
    }

    /**
     * 사용 중인 부서.
     */
    public List<?> selectUsedDeptList() {
        return cache.get("used", () -> deptMapper.selectUsedDeptList());
    }

    /**
     * 부서를 바꾼 뒤에 호출. 트랜잭션 안에서 바꾼 경우에는 커밋한 뒤에 호출한다.
     */
    public void clearCache() {
        cache.clear();
    }

    /**
     * 다른 부서가 사용 중인 부서 코드인지 확인.
     */
    public boolean isUsedDeptcd(DepartmentVO param) {
        Integer cnt = deptMapper.selectDeptcdCount(param);
        return cnt > 0;
    }

    public boolean hasChild(String deptno) {
        Integer cnt = deptMapper.selectDeptChildCount(deptno);
        return cnt > 0;
    }

    public boolean hasUser(String deptno) {
        Integer cnt = deptMapper.selectDeptUserCount(deptno);
        return cnt > 0;
    }
    
    /**
     * 부서저장.     
     */
    public void insertDepartment(DepartmentVO param) {
        if ("".equals(param.getParentno())) {
            param.setParentno(null); 
        }
            
        if (param.getDeptno() == null || "".equals(param.getDeptno())) {
             deptMapper.insertDepartment(param);
        } else {
             deptMapper.updateDepartment(param);
        }
        clearCache();
    }
 
    public DepartmentVO selectDepartmentOne(String param) {
        return deptMapper.selectDepartmentOne(param);
    }

    public void deleteDepartment(String param) {
        deptMapper.deleteDepartment(param);
        clearCache();
    }
    
}
