package gu.member;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import gu.common.Field3VO;
import gu.common.SearchVO;

/**
 * SQL은 resources/sql/member.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface MemberMapper {
    List<Field3VO> selectUserConfigList(String value);
    int saveUserConfig(Field3VO param);
    int deleteUserConfig(Field3VO param);
    Integer selectSearchMemberCount(SearchVO param);
    List<UserVO> selectSearchMemberList(SearchVO param);
    UserVO selectMemberForLogin(LoginVO param);
    int updateLoginTry(String value);
    int updateLoginSuccess(String value);
    int updatePasswordHash(Field3VO param);
    String selectPasswordHash(String value);
    String selectOtpSecret(String value);
    int updateOtpUsed(Field3VO param);
    int updateOtpSecret(Field3VO param);
    int deleteOtpSecret(String value);
    UserVO selectMemberForSession(String value);
    List<UserVO> selectDemoUserList();
    List<String> selectActiveUsernos(List<String> list);
    int insertLogIn(String value);
    int insertLogOut(String value);
}
