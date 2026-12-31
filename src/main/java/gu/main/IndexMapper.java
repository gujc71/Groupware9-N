package gu.main;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import gu.board.BoardReplyVO;
import gu.board.BoardVO;
import gu.sign.SignDocVO;

/**
 * SQL은 resources/sql/main.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface IndexMapper {
    List<BoardVO> selectRecentNews(String value);
    List<BoardReplyVO> selectTimeLine(String value);
    List<BoardVO> selectNoticeListTop5(String value);
    Integer selectMySignCount(String value);
    List<SignDocVO> selectRecentSign(String value);
}
