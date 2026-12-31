package gu.admin.stat;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import gu.attend.AttendVO;

/**
 * SQL은 resources/sql/adminStat.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface StatMapper {
    List<AttendVO> selectStatUserList(StatSearchVO param);
    Map<String, Object> selectStatSignSum(StatSearchVO param);
    List<Map<String, Object>> selectStatSignMonth(StatSearchVO param);
    List<Map<String, Object>> selectStatSignType(StatSearchVO param);
    List<Map<String, Object>> selectStatSignDept(StatSearchVO param);
    List<Map<String, Object>> selectStatSigner(StatSearchVO param);
    List<Map<String, Object>> selectStatSignDelay(StatSearchVO param);
    List<Map<String, Object>> selectStatExpense(StatSearchVO param);
    Map<String, Object> selectStatTodo(StatSearchVO param);
    List<Map<String, Object>> selectStatDayLogin(StatSearchVO param);
    List<Map<String, Object>> selectStatDaySign(StatSearchVO param);
    List<Map<String, Object>> selectStatDayBoard(StatSearchVO param);
    List<Map<String, Object>> selectStatResource(StatSearchVO param);
    List<Map<String, Object>> selectStatReserve(StatSearchVO param);
    List<Map<String, Object>> selectStatAuditDay(StatSearchVO param);
    List<Map<String, Object>> selectStatFailIp(StatSearchVO param);
    List<Map<String, Object>> selectStatFailUser(StatSearchVO param);
    List<Map<String, Object>> selectStatDownload(StatSearchVO param);
    Map<String, Object> selectStatOtp(StatSearchVO param);
    List<Map<String, Object>> selectStatNoOtp(StatSearchVO param);
    List<Map<String, Object>> selectStatIdle(StatSearchVO param);
}
