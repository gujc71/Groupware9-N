package gu.sign;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import gu.admin.organ.DepartmentVO;
import gu.common.Field3VO;
import gu.common.FileVO;

/**
 * SQL은 resources/sql/sign.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface SignMapper {
    Integer selectSignDocAuth(SignVO param);
    Integer selectSignApprovalCount(SignSearchVO param);
    List<SignDocVO> selectSignApprovalList(SignSearchVO param);
    Integer selectSignWaitCount(String value);
    Integer selectSignDraftCount(SignSearchVO param);
    List<SignDocVO> selectSignDraftList(SignSearchVO param);
    Integer selectSignDocViewCount(SignSearchVO param);
    List<SignDocVO> selectSignDocViewList(SignSearchVO param);
    int insertSignDoc(SignDocVO param);
    int updateSignDoc(SignDocVO param);
    int deleteSignValue(String value);
    int insertSignValue(Map<String, ?> param);
    int updateSignDocSnapshot(SignDocVO param);
    SignDocVO selectSignDocOne(String value);
    SignDocVO selectSignDocDeleted(String value);
    String selectSignDocLock(String value);
    int updateSignDocStatus(SignDocVO param);
    int deleteSignDoc(String value);
    String selectSignNumberKey(String value);
    int insertSignNumber(String value);
    Integer selectSignNumber(String value);
    int deleteSign(String value);
    int insertSign(SignVO param);
    int updateSignReceive(String value);
    int deleteSignPending(String value);
    List<SignVO> selectSign(String value);
    SignVO selectSignTurn(SignVO param);
    List<String> selectSignWaiter(String value);
    int updateSign(SignVO param);
    List<String> selectSignDelayList(Field3VO param);
    int updateSignRemind(Field3VO param);
    int updateSignSkip(String value);
    String selectSignNextStep(String value);
    String selectSignVersion(String value);
    Integer selectSignerBlocked(String value);
    int updateSignReset(String value);
    int updateSignDocCancel(SignDocVO param);
    String selectSignPathLast(SignDocVO param);
    List<SignVO> selectSignUser(List<String> list);
    List<SignPathVO> selectSignPathList(String value);
    int insertSignPath(SignPathVO param);
    int updateSignPath(SignPathVO param);
    int deleteSignPath(SignPathVO param);
    List<DepartmentVO> selectSignDeptList();
    int deleteSignRef(String value);
    int insertSignRef(SignVO param);
    List<SignVO> selectSignRef(String value);
    int updateSignRefRead(SignVO param);
    int deleteSignReceive(String value);
    int insertSignReceive(SignReceiveVO param);
    int updateSignReceiveOpen(String value);
    int updateSignReceiveStatus(SignReceiveVO param);
    List<SignReceiveVO> selectSignReceive(String value);
    List<String> selectSignReceiver(String value);
    List<FileVO> selectSignFileList(String value);
    int insertSignFile(FileVO param);
    int deleteSignFile(Map<String, ?> param);
    List<SignAbsenceVO> selectAbsenceList(String value);
    List<SignAbsenceVO> selectDeputyList(String value);
    Integer selectAbsenceOverlap(SignAbsenceVO param);
    int insertAbsence(SignAbsenceVO param);
    int deleteAbsence(SignAbsenceVO param);
    int insertSignHistory(SignHistoryVO param);
    List<SignHistoryVO> selectSignHistory(String value);
    int insertSignAlert(SignAlertVO param);
    int updateSignAlertRead(SignVO param);
    int deleteSignAlertRequest(String value);
    int deleteSignAlertUnread(String value);
    Integer selectSignAlertCount(String value);
    List<SignAlertVO> selectSignAlertList(String value);
}
