package gu.etc;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import gu.common.Field3VO;

/**
 * SQL은 resources/sql/alert.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface AlertMapper {
    int insertAlert(AlertVO param);
    Integer selectCommonAlertCount(String value);
    List<AlertVO> selectCommonAlertList(String value);
    String selectAlertUrl(Field3VO param);
    int updateAlertRead(Field3VO param);
    int updateAlertReadAll(String value);
    int insertAudit(AuditVO param);
    Integer selectAuditCount(AuditSearchVO param);
    List<AuditVO> selectAuditList(AuditSearchVO param);
}
