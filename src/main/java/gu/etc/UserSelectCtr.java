package gu.etc;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import gu.admin.organ.DeptSvc;
import gu.admin.organ.UserSvc;
import gu.common.SearchVO;
import gu.common.TreeMaker;
import gu.member.UserVO;

@Controller
public class UserSelectCtr {

    private final DeptSvc deptSvc;
    
    private final UserSvc userSvc;

    public UserSelectCtr(DeptSvc deptSvc, UserSvc userSvc) {
        this.deptSvc = deptSvc;
        this.userSvc = userSvc;
    }
    
    /**
     * 부서리스트.
     */
    @GetMapping("/deptSelect")
       public String deptSelect(ModelMap modelMap) {
        List<?> listview   = deptSvc.selectUsedDeptList();

        TreeMaker tm = new TreeMaker();
        String treeStr = tm.makeTreeByHierarchy(listview);
        
        modelMap.addAttribute("treeStr", treeStr);
        
        return "etc/deptSelect";
    }

    /**
     *  부서리스트 for 사용자.
     */
    @GetMapping("/userSelect")
    public String userSelect(ModelMap modelMap) {
        List<?> listview   = deptSvc.selectUsedDeptList();

        TreeMaker tm = new TreeMaker();
        String treeStr = tm.makeTreeByHierarchy(listview);
        
        modelMap.addAttribute("treeStr", treeStr);
        
        return "etc/userSelect";
    }
    
    /**
     * 선택된 부서의 User 리스트.
     */
    @GetMapping("/userSelectList")
    public String userSelectList(HttpServletRequest request, SearchVO searchVO, ModelMap modelMap) {
        String deptno = request.getParameter("deptno");
        searchVO.setSearchExt1(deptno);
        
        List<?> listview  = userSvc.selectUserListWithDept(searchVO);
        
        modelMap.addAttribute("listview", listview);
        
        return "etc/userSelectList";
    }
    
    /**
     *  부서리스트 for 사용자들.
     */
    @GetMapping("/userMultiSelect")
    public String userMultiSelect(ModelMap modelMap) {
        userSelect(modelMap);
        
        return "etc/userMultiSelect";
    }

    /**
     *  부서리스트 for 사용자들 - 결재 경로 지정용.
     */
    @GetMapping("/signPathSelect")
    public String signPathSelect(ModelMap modelMap) {
        userSelect(modelMap);
        
        return "etc/signPathSelect";
    }
    
    /**
     * User 리스트  for 사용자들.
     */
    @GetMapping("/userMultiSelectList")
    public String userMultiSelectList(HttpServletRequest request, SearchVO searchVO, ModelMap modelMap) {
        userSelectList(request, searchVO, modelMap);
        
        return "etc/userMultiSelectList";
    }    

    /**
     * 직원 이름 자동 완성에 쓰는 전체 직원. 화면에서 한 번만 받아서 거른다. (groupware.js의 fn_userComplete) Ajax
     */
    @GetMapping("/userNameList")
    @ResponseBody
    public List<UserName> userNameList() {
        List<UserName> users = userSvc.selectUserListWithDept(new SearchVO()).stream().map(o -> (UserVO) o)
                .map(user -> new UserName(user.getUserno(), user.getUsernm(), user.getDeptnm(), user.getUserpos())).toList();
        return users;
    }

    /** 아이디, 사진 등은 내려보내지 않는다 */
    public record UserName(String userno, String usernm, String deptnm, String userpos) {}
}
