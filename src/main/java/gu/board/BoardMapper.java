package gu.board;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import gu.admin.board.BoardGroupVO;
import gu.common.Field3VO;
import gu.common.FileVO;

/**
 * SQL은 resources/sql/board.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface BoardMapper {
    List<BoardGroupVO> selectUsedBoardGroupList();
    List<String> selectHiddenGroupList(String value);
    Integer selectBoardCount(BoardSearchVO param);
    List<BoardVO> selectBoardList(BoardSearchVO param);
    List<BoardVO> selectNoticeList(BoardSearchVO param);
    int insertBoard(BoardVO param);
    int updateBoard(BoardVO param);
    BoardVO selectBoardOne(Field3VO param);
    List<BoardVO> selectBoardTempList(String value);
    List<BoardVO> selectBoardReserveList(String value);
    List<BoardVO> selectBoardMustList();
    int updateBoardMustDone(String value);
    List<Field3VO> selectBoardReaderList(String value);
    List<String> selectBoardReplyUsers(String value);
    String selectBoardAuth(BoardVO param);
    int updateBoardRead(Field3VO param);
    String selectBoardLock(String brdno);
    int insertBoardLike(Field3VO param);
    int updateBoardLikeCount(Field3VO param);
    int deleteBoardOne(BoardVO param);
    List<FileVO> selectBoardFileList(String value);
    int insertBoardFile(FileVO param);
    int deleteBoardFile(Map<String, ?> param);
    List<BoardReplyVO> selectBoardReplyList(String value);
    int insertBoardReply(BoardReplyVO param);
    int updateBoardReplyRoot(String value);
    BoardReplyVO selectBoardReplyOne(String value);
    BoardReplyVO selectBoardReplyParent(String value);
    int updateBoardReplyOrder(BoardReplyVO param);
    Integer selectBoardReplyMaxOrder(String value);
    Integer selectBoardReplyChild(String value);
    String selectBoardReplyAuth(BoardReplyVO param);
    int deleteBoardReply(BoardReplyVO param);
    int updateBoardReplyOrderOnDelete(BoardReplyVO param);
    int updateBoardReply(BoardReplyVO param);
}
