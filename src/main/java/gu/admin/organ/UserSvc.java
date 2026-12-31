package gu.admin.organ;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import gu.common.Field3VO;
import gu.common.PasswordUtil;
import gu.common.SearchVO;
import gu.member.UserVO;

@Service
public class UserSvc {

    private final UserMapper userMapper;    
    public UserSvc(UserMapper userMapper) {
        this.userMapper = userMapper;
    }
        
    public List<?> selectUserList(String param) {
        return userMapper.selectUserList(param);
    }
    
    public List<?> selectUserListWithDept(SearchVO param) {
        return userMapper.selectUserListWithDept(param);
    }
    
    /**
     * 사용자 저장. 신규 사용자의 비밀번호는 해시로 전달한다. 부서, 직위 등이 바뀌면 이력을 남긴다.
     */
    @Transactional
    public void insertUser(UserVO param) {
        if (param.getUserno() == null || "".equals(param.getUserno())) {
            param.setUserno(null);
            userMapper.insertUser(param);
            saveUserDept(param);
            insertHist(null, param.getUserno(), param.getAdminno());
        } else {
            UserVO before = userMapper.selectUserSummary(param.getUserno());
            userMapper.updateUser(param);
            saveUserDept(param);
            insertHist(before, param.getUserno(), param.getAdminno());
        }
    }

    /**
     * 엑셀로 등록한 사용자. 한 명이라도 저장하지 못하면 모두 취소한다.
     */
    @Transactional
    public void insertUsers(List<UserVO> users) {
        users.forEach(this::insertUser);
    }

    private void saveUserDept(UserVO param) {
        userMapper.deleteUserDept(param.getUserno());
        String subdepts = param.getSubdepts() == null ? "" : param.getSubdepts();
        Set<String> used = new HashSet<String>();
        used.add(param.getDeptno());
        for (String item : subdepts.split(",")) {
            if (item.matches("\\d{1,9}:\\w{1,4}")) {
                String[] dept = item.split(":");
                if (used.add(dept[0])) {
                    userMapper.insertUserDept(new Field3VO(param.getUserno(), dept[0], dept[1]));
                }
            }
        }
    }

    private void insertHist(UserVO before, String userno, String adminno) {
        UserVO after = userMapper.selectUserSummary(userno);
        UserVO old = before == null ? new UserVO() : before;
        insertHist(userno, adminno, "부서", old.getDeptnm(), after.getDeptnm());
        insertHist(userno, adminno, "직위", old.getUserposnm(), after.getUserposnm());
        insertHist(userno, adminno, "겸직", old.getSubdepts(), after.getSubdepts());
        insertHist(userno, adminno, "역할", old.getUserrole(), after.getUserrole());
        insertHist(userno, adminno, "관리 권한", old.getAdminperm(), after.getAdminperm());
        insertHist(userno, adminno, "상태", old.getUserstatus(), after.getUserstatus());
        if (before != null) {
            insertHist(userno, adminno, "이름", old.getUsernm(), after.getUsernm());
        }
    }

    private void insertHist(String userno, String adminno, String type, String before, String after) {
        String oldValue = before == null ? "" : before;
        String newValue = after == null ? "" : after;
        if (oldValue.equals(newValue)) {
            return;
        }
        UserHistVO param = new UserHistVO();
        param.setUserno(userno);
        param.setAdminno(adminno);
        param.setUhtype(type);
        param.setUhbefore(oldValue);
        param.setUhafter(newValue);
        userMapper.insertUserHist(param);
    }

    public List<?> selectUserHistList(String userno) {
        return userMapper.selectUserHistList(userno);
    }
    
    public String selectUserId(String param) {
        return userMapper.selectUserId(param);
    }

    public UserVO selectUserOne(String param) {
        return userMapper.selectUserOne(param);
    }
    
    /**
     * 승인 대기 계정 승인.
     */
    public void updateUserApprove(String param, String adminno) {
        UserVO before = userMapper.selectUserSummary(param);
        if (userMapper.updateUserApprove(param) > 0) {
            insertHist(before, param, adminno);
        }
    }

    public void deleteUser(String param) {
        userMapper.deleteUser(param);
    }

    /*
     * 사용자 
     */
    public void updateUserByMe(UserVO param) {
        userMapper.updateUserByMe(param);
    }
    
    /**
     * 비밀번호 변경. temporary: 다음에 로그인할 때 반드시 바꿔야 하는 임시 비밀번호
     */
    public void updateUserPassword(String userno, String userpw, boolean temporary) {
        userMapper.updateUserPassword(new Field3VO(userno, PasswordUtil.hash(userpw), temporary ? "Y" : "N"));
    }

}
