package gu.admin.organ;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import gu.common.FileUtil;
import gu.common.FileVO;
import gu.common.PasswordUtil;
import gu.common.TreeMaker;
import gu.common.UserError;
import gu.etc.EtcSvc;
import gu.member.MemberSvc;
import gu.member.UserVO;
import gu.messenger.MessengerHandler;

@Controller
public class UserCtr {

    private final DeptSvc deptSvc;
    
    private final UserSvc userSvc;
    
    private final EtcSvc etcSvc;

    private final MemberSvc memberSvc;

    private final MessengerHandler messengerHandler;
    private final UserExcel userExcel;

    public UserCtr(DeptSvc deptSvc, UserSvc userSvc, EtcSvc etcSvc, MemberSvc memberSvc, MessengerHandler messengerHandler, UserExcel userExcel) {
        this.deptSvc = deptSvc;
        this.userSvc = userSvc;
        this.etcSvc = etcSvc;
        this.memberSvc = memberSvc;
        this.messengerHandler = messengerHandler;
        this.userExcel = userExcel;
    }
    
    /**
     * 리스트.
     */
    @GetMapping("/adminUser")
       public String user(HttpServletRequest request, ModelMap modelMap) {
        List<?> listview   = deptSvc.selectDeptList();

        TreeMaker tm = new TreeMaker();
        String treeStr = tm.makeTreeByHierarchy(listview);
        
        modelMap.addAttribute("treeStr", treeStr);
        modelMap.addAttribute("deptList", listview);
        modelMap.addAttribute("posList", etcSvc.selectClassCode("3"));
        
        return "admin/organ/User";
    }
    
    /**
     * User 리스트.
     */
    @GetMapping("/adminUserList")
    public String userList(HttpServletRequest request, ModelMap modelMap) {
        String deptno = request.getParameter("deptno");

        return userListView(modelMap, deptno);
    }
    
    /**
     * 지정된 부서의 사용자 리스트.     
     */
    public String userListView(ModelMap modelMap, String deptno) {

        List<?> listview  = userSvc.selectUserList(deptno);
        
        modelMap.addAttribute("listview", listview);
        
        return "admin/organ/UserList";
    }
    
    /**
     * 사용자 저장.
     * 신규 사용자는 저장 전에 중복 확인 
     */
    @PostMapping("/adminUserSave")
    public String userSave(HttpServletRequest request, HttpServletResponse response, ModelMap modelMap, @Valid UserVO userInfo) {

        if (userInfo.getUserrole() == null || !userInfo.getUserrole().matches("[AMU]")) {
            userInfo.setUserrole("U");
        }
        if (userInfo.getUserstatus() == null || !userInfo.getUserstatus().matches("[API]")) {
            userInfo.setUserstatus("A");
        }
        if (userInfo.getUserpos() == null || "".equals(userInfo.getUserpos())) {
            userInfo.setUserpos("01");
        }
        boolean isNew = userInfo.getUserno() == null || "".equals(userInfo.getUserno());
        UserVO before = isNew ? null : userSvc.selectUserOne(userInfo.getUserno());
        if (!isNew && !canEdit(request, before)) {
            throw new UserError("관리자 계정은 관리자만 수정할 수 있습니다.");
        }
        if (!isAdmin(request)) {     // 조직 관리 권한만 있으면 관리자 역할과 권한을 줄 수 없다
            if ("A".equals(userInfo.getUserrole())) {
                userInfo.setUserrole("U");
            }
            userInfo.setAdminperm(isNew ? null : before.getAdminperm());
        } else {
            String perm = userInfo.getAdminperm() == null ? "" : userInfo.getAdminperm().replaceAll("[^BOSTR]", "");
            userInfo.setAdminperm("A".equals(userInfo.getUserrole()) || "".equals(perm) ? null : perm);
        }
        // 자기 자신의 권한/상태를 낮춰서 관리자 화면에 못 들어오는 것을 방지
        if (getUserno(request).equals(userInfo.getUserno())) {
            userInfo.setUserrole(before.getUserrole());
            userInfo.setAdminperm(before.getAdminperm());
            userInfo.setUserstatus("A");
        }
        if (userInfo.getHiredate() != null && !userInfo.getHiredate().matches("\\d{4}-\\d{2}-\\d{2}")) {
            userInfo.setHiredate(null);
        }
        userInfo.setAdminno(getUserno(request));

        if (isNew) {
            String userid = userSvc.selectUserId(userInfo.getUserid());
            if (userid != null) {
                return "common/blank"; 
            }
            String error = PasswordUtil.check(userInfo.getUserpw(), userInfo.getUserid());
            if (error != null) {
                throw new UserError(error);
            }
            userInfo.setUserpw(PasswordUtil.hash(userInfo.getUserpw()));
            userInfo.setPwchange("Y");
        }
        FileUtil fs = new FileUtil();
        FileVO fileInfo = fs.saveImage(userInfo.getPhotofile());
        if (fileInfo != null) {
            userInfo.setPhoto(fileInfo.getRealname());
        }
        userSvc.insertUser(userInfo);

        // 부서를 옮긴 경우에도 화면에서 선택한 부서의 목록을 보여준다.
        String listDeptno = request.getParameter("listDeptno");
        return userListView(modelMap, listDeptno == null || "".equals(listDeptno) ? userInfo.getDeptno() : listDeptno);
    }

    private String getUserno(HttpServletRequest request) {
        return request.getSession().getAttribute("userno").toString();
    }

    private boolean isAdmin(HttpServletRequest request) {
        return "A".equals(request.getSession().getAttribute("userrole"));
    }

    /**
     * 관리자와 관리 권한이 있는 계정은 관리자만 바꿀 수 있다. 비밀번호를 초기화해서 권한을 얻는 것도 막는다.
     */
    private boolean canEdit(HttpServletRequest request, UserVO target) {
        return target != null && (isAdmin(request) || getUserno(request).equals(target.getUserno())
                || (!"A".equals(target.getUserrole()) && target.getAdminperm() == null));
    }

    /**
     * 비밀번호 초기화. 임시 비밀번호는 이 화면에서만 볼 수 있고, 다음에 로그인할 때 바꿔야 한다. 잠긴 계정도 풀리고, 이미 로그인한 기기에서는 로그아웃된다.
     */
    @PostMapping("/adminUserPasswordSave")
    @ResponseBody
    public Map<String, ?> userPasswordSave(HttpServletRequest request, String userno) {
        if (!canEdit(request, userSvc.selectUserOne(userno))) {
            return Map.of("error", "관리자 계정은 관리자만 초기화할 수 있습니다.");
        }
        String userpw = PasswordUtil.newTemporary();
        userSvc.updateUserPassword(userno, userpw, true);
        messengerHandler.closeUser(userno);
        return Map.of("userpw", userpw);
    }

    /**
     * 2단계 인증 초기화. 휴대폰을 바꿔서 로그인하지 못하는 경우에 사용한다. 다음에 로그인할 때 인증 앱을 다시 등록한다.
     */
    @PostMapping("/adminUserOtpDelete")
    @ResponseBody
    public String userOtpDelete(HttpServletRequest request, String userno) {
        boolean ok = canEdit(request, userSvc.selectUserOne(userno));
        if (ok) {
            memberSvc.deleteOtp(userno);
        }
        return ok ? "OK" : "관리자 계정은 관리자만 초기화할 수 있습니다.";
    }

    /**
     * 인사 변경 이력.
     */
    @GetMapping("/adminUserHistList")
    @ResponseBody
    public List<?> userHistList(String userno) {
        return userSvc.selectUserHistList(userno);
    }

    /**
     * 직원 일괄 등록용 엑셀 양식.
     */
    @GetMapping("/adminUserExcelForm")
    public void userExcelForm(HttpServletResponse response) throws IOException {
        userExcel.writeForm(response);
    }

    /**
     * 엑셀로 직원 일괄 등록. 오류가 있으면 아무것도 저장하지 않고 오류 목록을 반환한다.
     */
    @PostMapping("/adminUserExcelSave")
    @ResponseBody
    public Map<String, ?> userExcelSave(HttpServletRequest request, MultipartFile excelfile) {
        List<String> errors = new ArrayList<String>();
        List<UserVO> users = userExcel.read(excelfile, errors);
        if (errors.isEmpty()) {
            users.parallelStream().forEach(user -> user.setUserpw(PasswordUtil.hash(user.getUserpw())));
            users.forEach(user -> user.setAdminno(getUserno(request)));
            userSvc.insertUsers(users);
        }
        return Map.of("count", users.size(), "errors", errors);
    }

    /**
     * 승인 대기 계정 승인.
     */
    @PostMapping("/adminUserApprove")
    public String userApprove(HttpServletRequest request, ModelMap modelMap, UserVO userInfo) {
        if (canEdit(request, userSvc.selectUserOne(userInfo.getUserno()))) {
            userSvc.updateUserApprove(userInfo.getUserno(), getUserno(request));
        }

        return userListView(modelMap, userInfo.getDeptno());
    }
    
    /**
     * ID 중복 확인.
     */
    @GetMapping("/adminUserIdCheck")
    @ResponseBody
    public String userIdCheck(HttpServletRequest request) {
        String userid = request.getParameter("userid");

        userid = userSvc.selectUserId(userid);

        return userid;
    }
    
    /**
     * 사용자 조회.
     */
    @GetMapping("/adminUserRead")
    @ResponseBody
    public UserVO userRead(HttpServletRequest request) {
        String userno = request.getParameter("userno");
        
        return userSvc.selectUserOne(userno);
    }
    
    /**
     * 사용자 삭제.
     */
    @PostMapping("/adminUserDelete")
    public String userDelete(HttpServletRequest request, ModelMap modelMap, UserVO userInfo) {
        
        // 로그인한 관리자 본인은 삭제할 수 없다.
        if (!getUserno(request).equals(userInfo.getUserno()) && canEdit(request, userSvc.selectUserOne(userInfo.getUserno()))) {
            userSvc.deleteUser(userInfo.getUserno());
        }
        
        return userListView(modelMap, userInfo.getDeptno());
    }
}
