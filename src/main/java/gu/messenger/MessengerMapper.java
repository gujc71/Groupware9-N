package gu.messenger;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import gu.common.Field3VO;

/**
 * SQL은 resources/sql/messenger.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface MessengerMapper {
    List<RoomVO> selectRoomList(Map<String, ?> param);
    Integer selectUnreadCount(String value);
    List<RoomMemberVO> selectRoomMember(String value);
    String selectDirectRoom(Field3VO param);
    String selectSelfRoom(String value);
    List<String> selectUserForUpdate(List<String> list);
    int insertRoom(RoomVO param);
    int insertRoomMember(Field3VO param);
    int insertRoomInvite(Field3VO param);
    int deleteRoomMember(Field3VO param);
    RoomVO selectRoomForUpdate(String value);
    int updateRoomTitle(Field3VO param);
    int updateRoomInviteyn(Field3VO param);
    int updateRoomNotice(Field3VO param);
    int updateRoomManager(Field3VO param);
    String selectNextManager(String value);
    int updateMemberAlert(Field3VO param);
    int updateMemberPin(Field3VO param);
    int updateMemberHide(Field3VO param);
    int updateMemberShow(Field3VO param);
    String selectSourceRoom(Field3VO param);
    List<RoomVO> selectSourceRoomList();
    String selectSourceTitle(Field3VO param);
    List<String> selectSourceMember(Field3VO param);
    List<MessageVO> selectMessageList(Map<String, ?> param);
    MessageVO selectMessageOne(Integer value);
    MessageVO selectMessageReadable(Field3VO param);
    Integer selectMessageByClient(Field3VO param);
    int insertMessage(MessageVO param);
    int insertMention(Map<String, ?> param);
    int insertEdit(MessageVO param);
    int updateMessage(MessageVO param);
    int deleteMessage(Field3VO param);
    int deleteMentionByMessage(Integer value);
    int deleteReactionByMessage(Integer value);
    int deleteBookmarkByMessage(Integer value);
    int clearNoticeByMessage(Integer value);
    int updateReadno(Field3VO param);
    Integer selectReadno(Field3VO param);
    List<Field3VO> selectReactionList(List<Integer> list);
    int insertReaction(Field3VO param);
    int deleteReaction(Field3VO param);
    int insertBookmark(Field3VO param);
    int deleteBookmark(Field3VO param);
    List<MessageVO> selectMessageSearch(MessageSearchVO param);
    int insertReserveMessage(ReserveMessageVO param);
    int updateReserveMessage(ReserveMessageVO param);
    int deleteReserveMessage(ReserveMessageVO param);
    Integer selectReserveCount(String value);
    List<ReserveMessageVO> selectReserveMessageList(String value);
    List<ReserveMessageVO> selectReserveDue();
    int updateReserveStart(Integer value);
    int updateReserveFail(Field3VO param);
    int deleteReserveDone(Integer value);
    List<String> selectMeetingUser();
    int insertPushQueue(Field3VO param);
    List<Field3VO> selectPushQueue(String value);
    int deletePushQueue();
    int saveOnline(Map<String, ?> param);
    int deleteOnline();
    List<Field3VO> selectOnline(String value);
    int savePushSub(PushSubVO param);
    int deletePushSub(String value);
    int deletePushSubMine(Field3VO param);
    int deletePushSubOld(String value);
    List<PushSubVO> selectPushSub(List<String> list);
    int insertConfigOnce(Field3VO param);
    String selectConfigOne(String value);
    List<MessageVO> selectExpiredMessage(Integer value);
    int deleteExpiredMessage(Map<String, ?> param);
    int clearExpiredNotice(List<Integer> list);
    List<MessageVO> selectRecalledMessage(Integer value);
    int purgeMessage(List<Integer> list);
    Integer selectFileUse(String value);
    int insertAuditRequest(AuditRequestVO param);
    List<AuditRequestVO> selectAuditRequestList();
    AuditRequestVO selectAuditRequestOne(Integer value);
    int updateAuditRequest(Field3VO param);
    Integer selectAuditMessageCount(AuditRequestVO param);
    List<MessageVO> selectAuditMessageList(AuditRequestVO param);
}
