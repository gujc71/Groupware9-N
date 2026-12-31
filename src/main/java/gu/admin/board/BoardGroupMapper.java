package gu.admin.board;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import gu.common.Field3VO;
import gu.common.TreeVO;

/**
 * SQL은 resources/sql/boardGroup.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface BoardGroupMapper {
    List<TreeVO> selectBoardGroupList();
    List<BoardGroupVO> selectBoardMenuList();
    int insertBoardGroup(BoardGroupVO param);
    int updateBoardGroup(BoardGroupVO param);
    BoardGroupVO selectBoardGroupOne(String value);
    int deleteBoardGroup(String value);
    int deleteBoardAuthList(String value);
    int insertBoardAuth(Field3VO param);
}
