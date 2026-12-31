package gu.etc;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import gu.board.BoardSearchVO;
import gu.board.BoardVO;

/**
 * SQL은 resources/sql/etc.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface EtcMapper {
    Integer selectAlertCount(String value);
    List<BoardVO> selectRecentAlertList(String value);
    List<BoardVO> selectAlertList(String value);
    Integer selectUserPostCount(BoardSearchVO param);
    List<BoardVO> selectUserPostList(BoardSearchVO param);
    Integer selectFileAuth(Map<String, ?> param);
    String selectUserDeptno(String value);
    List<ClassCodeVO> selectClassCode(String value);
}
