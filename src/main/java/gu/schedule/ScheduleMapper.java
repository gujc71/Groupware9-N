package gu.schedule;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import gu.common.Field3VO;
import gu.common.SearchVO;

/**
 * SQL은 resources/sql/schedule.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface ScheduleMapper {
    Integer selectTodayScheduleCount(String value);
    List<ScheduleVO> selectUpcomingScheduleList(String value);
    List<ScheduleDetailVO> selectScheduleListForCalendar(Map<String, ?> param);
    List<ScheduleDetailVO> selectHolidayList();
    Integer selectScheduleCount(SearchVO param);
    List<ScheduleVO> selectScheduleList(SearchVO param);
    int insertSchedule(ScheduleVO param);
    int updateSchedule(ScheduleVO param);
    int insertScheduleDetail(List<ScheduleDetailVO> list);
    int deleteScheduleDetail(String value);
    ScheduleVO selectScheduleOne(ScheduleVO param);
    ScheduleVO selectScheduleOneForRead(ScheduleVO param);
    int deleteSchedule(ScheduleVO param);
    List<String> selectExceptList(String value);
    int insertExcept(Field3VO param);
    int deleteDetailDate(Field3VO param);
    Integer selectDetailCount(String value);
    List<AttendeeVO> selectAttendeeList(String value);
    int insertAttendee(AttendeeVO param);
    int deleteAttendee(AttendeeVO param);
    int updateAttendeeReset(String value);
    int updateAttendeeReply(AttendeeVO param);
    List<ScheduleDetailVO> selectBusyList(Map<String, ?> param);
    List<Field3VO> selectUserNames(Map<String, ?> param);
    List<ScheduleDetailVO> selectAlarmList();
    int updateAlarmDone(ScheduleDetailVO param);
    String selectIcalKey(String value);
    int updateIcalKey(Field3VO param);
    String selectIcalUser(String value);
    List<ScheduleVO> selectIcalList(String value);
    Integer selectSameSchedule(ScheduleVO param);
    List<HolidayVO> selectHolidayAdminList(Integer value);
    int insertHoliday(HolidayVO param);
    int deleteHoliday(String value);
}
