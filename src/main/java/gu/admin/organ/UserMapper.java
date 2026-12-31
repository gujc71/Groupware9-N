package gu.admin.organ;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import gu.common.Field3VO;
import gu.common.SearchVO;
import gu.member.UserVO;

/**
 * SQL은 resources/sql/adminUser.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface UserMapper {
    List<UserVO> selectUserList(String value);
    List<UserVO> selectUserListWithDept(SearchVO param);
    String selectUserId(String value);
    int insertUser(UserVO param);
    int updateUser(UserVO param);
    int updateUserByMe(UserVO param);
    UserVO selectUserOne(String value);
    int deleteUser(String value);
    int updateUserApprove(String value);
    int updateUserPassword(Field3VO param);
    int deleteUserDept(String value);
    int insertUserDept(Field3VO param);
    UserVO selectUserSummary(String value);
    int insertUserHist(UserHistVO param);
    List<UserHistVO> selectUserHistList(String value);
}
