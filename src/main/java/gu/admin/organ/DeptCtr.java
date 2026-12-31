package gu.admin.organ;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import gu.common.SearchVO;
import gu.common.TreeMaker;

@Controller
public class DeptCtr {

    private final DeptSvc deptSvc;
    
    private final UserSvc userSvc;

    public DeptCtr(DeptSvc deptSvc, UserSvc userSvc) {
        this.deptSvc = deptSvc;
        this.userSvc = userSvc;
    }
    
    /**
     * 리스트.
     */
    @GetMapping("/adminDeptTree")
       public String department(HttpServletRequest request, ModelMap modelMap) {
        List<?> listview   = deptSvc.selectDeptList();

        TreeMaker tm = new TreeMaker();
        String treeStr = tm.makeTreeByHierarchy(listview);
        
        modelMap.addAttribute("treeStr", treeStr);
        modelMap.addAttribute("userList", userSvc.selectUserListWithDept(new SearchVO()));
        
        return "admin/organ/DeptTree";
    }
    
    /**
     * 부서 등록.
     */
    @PostMapping("/adminDeptSave")
    @ResponseBody
    public Object departmentSave(@Valid DepartmentVO deptInfo) {
        
        String deptcd = deptInfo.getDeptcd() == null ? "" : deptInfo.getDeptcd().trim();
        if (!deptcd.matches("[A-Za-z0-9-]{0,20}")) {
            return "BadCode";
        }
        deptInfo.setDeptcd("".equals(deptcd) ? null : deptcd);
        if ("".equals(deptInfo.getDeptno())) {
            deptInfo.setDeptno(null);
        }
        if (deptInfo.getDeptcd() != null && deptSvc.isUsedDeptcd(deptInfo)) {
            return "UsedCode";
        }
        if ("".equals(deptInfo.getManagerno())) {
            deptInfo.setManagerno(null);
        }
        if (deptInfo.getSortno() == null || !deptInfo.getSortno().matches("-?\\d{1,6}")) {
            deptInfo.setSortno("0");
        }
        if (!"N".equals(deptInfo.getUseflag())) {
            deptInfo.setUseflag("Y");
        }
        deptSvc.insertDepartment(deptInfo);
        
        return deptInfo;
    }

    /**
     * 부서 정보(하나).
     */ 
    @GetMapping("/adminDeptRead")
    @ResponseBody
    public DepartmentVO departmentRead(HttpServletRequest request) {
        
        String deptno = request.getParameter("deptno");
        
        DepartmentVO deptInfo = deptSvc.selectDepartmentOne(deptno);
        
        return deptInfo;
    }
    
    /**
     * 부서 삭제.
     */
    @PostMapping("/adminDeptDelete")
    @ResponseBody
    public String departmentDelete(HttpServletRequest request) {
        
        String deptno = request.getParameter("deptno");
        
        if (deptSvc.hasUser(deptno)) {
            return "HasUser";
        }
        if (deptSvc.hasChild(deptno)) {
            return "HasChild";
        }
        deptSvc.deleteDepartment(deptno);
        
        return "OK";
    }

}
