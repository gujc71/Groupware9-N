package gu.reserve;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

/**
 * SQL은 resources/sql/reserve.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface ReserveMapper {
    List<ResourceVO> selectResourceList(Object param);
    ResourceVO selectResourceOne(String value);
    String selectResourceLock(String value);
    int insertResource(ResourceVO param);
    int updateResource(ResourceVO param);
    int deleteResource(String value);
    List<ReserveVO> selectReserveList(Map<String, ?> param);
    List<ReserveVO> selectMyReserve(String value);
    ReserveVO selectReserveOne(String value);
    ReserveVO selectReserveConflict(ReserveVO param);
    int insertReserve(ReserveVO param);
    int updateReserve(ReserveVO param);
    int deleteReserve(String value);
    int deleteReserveBySchedule(Map<String, ?> param);
    List<ResourceVO> selectScheduleResource(String value);
}
