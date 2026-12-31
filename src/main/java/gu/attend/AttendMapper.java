package gu.attend;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import gu.common.Field3VO;

/**
 * SQL은 resources/sql/attend.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface AttendMapper {
    List<Field3VO> selectConfigList();
    int saveConfig(Field3VO param);
    int deleteConfig(String value);
    int deleteUiConfig();
    List<AttendVO> selectTeamUsers(Map<String, ?> param);
    List<AttendVO> selectWorkList(Map<String, ?> param);
    int insertWorkStart(AttendVO param);
    int updateWorkEnd(AttendVO param);
    int saveWork(AttendVO param);
    List<LeaveVO> selectLeavePeriod(Map<String, ?> param);
    int insertLeave(LeaveVO param);
    int deleteLeaveByDoc(String value);
    int deleteLeaveAdjust(String value);
    List<LeaveVO> selectLeaveList(Map<String, ?> param);
    List<LeaveSumVO> selectLeaveSum(Map<String, ?> param);
}
