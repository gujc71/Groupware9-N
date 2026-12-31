package gu.admin.organ;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import gu.common.TreeVO;

/**
 * SQL은 resources/sql/adminDept.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface DeptMapper {
    List<TreeVO> selectDeptList();
    List<TreeVO> selectUsedDeptList();
    Integer selectDeptcdCount(DepartmentVO param);
    Integer selectDeptChildCount(String value);
    Integer selectDeptUserCount(String value);
    int insertDepartment(DepartmentVO param);
    int updateDepartment(DepartmentVO param);
    DepartmentVO selectDepartmentOne(String value);
    int deleteDepartment(String value);
}
