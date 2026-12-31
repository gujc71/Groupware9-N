package gu.admin.demo;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import gu.admin.board.BoardGroupVO;
import gu.admin.organ.DepartmentVO;
import gu.attend.AttendVO;
import gu.member.UserVO;
import gu.reserve.ResourceVO;

/**
 * SQL은 resources/sql/demo.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface DemoMapper {
    Integer selectDemoCount();
    String selectDemoDeptno(String value);
    int updateDemoDept(DepartmentVO param);
    int updateDemoDeptManager(DepartmentVO param);
    String selectDemoUserno(String value);
    int updateDemoUser(UserVO param);
    List<BoardGroupVO> selectDemoBoardGroup();
    String selectDemoBoardGroupNo();
    int updateDemoBoardGroup(String value);
    int insertDemoBoardRead(String value);
    String selectDemoResourceNo(String value);
    int insertDemoResource(ResourceVO param);
    int updateDemoResource(String value);
    int insertDemoWorks(List<AttendVO> list);
    int insertDemoUserHist();
    int demoDelAlert();
    int demoDelUserDept();
    int demoDelUserConfig();
    int demoDelUserHist();
    int demoDelContact();
    int demoDelReserve();
    int demoUpdResource();
    int demoDelWork();
    int demoDelLeave();
    int demoDelBoardAuth();
    int demoDelBoardFile();
    int demoDelBoardLike();
    int demoUpdBoardLike();
    int demoDelBoardRead();
    int demoDelReply();
    int demoUpdReply();
    int demoDelBoard();
    int demoUpdBoardGroup();
    int demoDelSign();
    int demoDelSignRef();
    int demoDelSignHistory();
    int demoDelSignFile();
    int demoDelSignReceive();
    int demoDelSignAlert();
    int demoDelSignAbsence();
    int demoDelSignPath();
    int demoDelSignValue();
    int demoDelSignDoc();
    int demoDelSchAttendee();
    int demoDelSchExcept();
    int demoDelSchDetail();
    int demoDelSch();
    int demoDelTaskReply();
    int demoDelTaskFile();
    int demoDelTaskTime();
    int demoDelTemplate();
    int demoDelTask();
    int demoUpdTask();
    int demoDelProjectMember();
    int demoDelProject();
    int demoDelMention();
    int demoDelReaction();
    int demoDelBookmark();
    int demoDelEdit();
    int demoDelReserveMessage();
    int demoDelAuditRequest();
    int demoDelMessage();
    int demoDelRoomMember();
    int demoDelRoom();
    int demoDelPushSub();
    int demoDelLoginout();
    int demoUpdUser();
    int demoUpdDept();
    int deleteAllRows(String value);
    int allDelConfig();
    int allDelHoliday();
    int allDelUser(String value);
    int allDelDept(String value);
    int allUpdDept();
    int baseInsCode();
    int baseInsConfig();
    int baseInsBoardGroup();
    int baseInsDocType();
    int baseInsHoliday();
}
