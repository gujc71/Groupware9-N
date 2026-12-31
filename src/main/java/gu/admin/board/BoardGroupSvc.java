package gu.admin.board;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import gu.board.BoardMapper;
import gu.common.Field3VO;
import gu.common.TtlCache;

@Service
public class BoardGroupSvc {

    private final BoardGroupMapper boardGroupMapper;
    private final BoardMapper boardMapper;    
    private final TransactionTemplate tx;

    public BoardGroupSvc(BoardGroupMapper boardGroupMapper, BoardMapper boardMapper, TransactionTemplate tx) {
        this.boardGroupMapper = boardGroupMapper;
        this.boardMapper = boardMapper;
        this.tx = tx;
    }

    private final TtlCache<String, List<BoardGroupVO>> usedCache = new TtlCache<String, List<BoardGroupVO>>(600);
    private final TtlCache<String, List<BoardGroupVO>> menuCache = new TtlCache<String, List<BoardGroupVO>>(600);
    private final TtlCache<String, List<?>> treeCache = new TtlCache<String, List<?>>(600);
    private final TtlCache<String, Set<String>> hiddenCache = new TtlCache<String, Set<String>>(60);     // 부서를 옮기면 1분 안에 바뀐다
        
    public List<?> selectBoardGroupList() {
        return treeCache.get("all", () -> boardGroupMapper.selectBoardGroupList());
    }

    /**
     * 사용 중인 게시판 목록.
     */
    public List<BoardGroupVO> selectUsedBoardGroupList() {
        return usedCache.get("used", () -> boardMapper.selectUsedBoardGroupList());
    }

    /**
     * 왼쪽 메뉴에 표시할 게시판. 상위/하위 게시판을 계층형으로 구성한다.
     */
    public List<BoardGroupVO> selectBoardMenuList() {
        return menuCache.get("menu", () -> makeMenuTree(boardGroupMapper.selectBoardMenuList()));
    }

    /**
     * 사용자가 볼 수 있는 메뉴. 볼 수 없는 게시판은 볼 수 있는 하위 게시판이 있을 때만 분류로 남긴다.
     */
    public List<BoardGroupVO> selectBoardMenuList(String userno) {
        Set<String> hidden = selectHiddenGroups(userno);
        return hidden.isEmpty() ? selectBoardMenuList() : filterMenu(selectBoardMenuList(), hidden);
    }

    private List<BoardGroupVO> filterMenu(List<BoardGroupVO> list, Set<String> hidden) {
        List<BoardGroupVO> ret = new ArrayList<BoardGroupVO>();
        for (BoardGroupVO node : list) {        // 메뉴는 모든 사용자가 함께 쓰므로 복사해서 바꾼다
            List<BoardGroupVO> children = filterMenu(node.getChildren(), hidden);
            boolean hide = hidden.contains(node.getBgno());
            if (hide && children.isEmpty()) {
                continue;
            }
            BoardGroupVO copy = new BoardGroupVO();
            copy.setBgno(node.getBgno());
            copy.setBgname(node.getBgname());
            copy.setBgused(hide ? "N" : node.getBgused());
            copy.getChildren().addAll(children);
            ret.add(copy);
        }
        return ret;
    }

    /**
     * 조회 권한이 지정된 게시판 중 사용자가 볼 수 없는 것.
     */
    public Set<String> selectHiddenGroups(String userno) {
        return hiddenCache.get(userno, () -> Set.copyOf(boardMapper.selectHiddenGroupList(userno)));
    }

    private List<BoardGroupVO> makeMenuTree(List<BoardGroupVO> list) {
        Map<String, BoardGroupVO> nodes = new LinkedHashMap<String, BoardGroupVO>();
        for (BoardGroupVO node : list) {
            nodes.put(node.getBgno(), node);
        }
        List<BoardGroupVO> rootlist = new ArrayList<BoardGroupVO>();
        for (BoardGroupVO node : list) {
            if (node.getBgparent() == null) {
                rootlist.add(node);
            } else if (nodes.containsKey(node.getBgparent())) {
                nodes.get(node.getBgparent()).getChildren().add(node);
            }
        }
        // 최상위가 분류용 하나뿐이면(기본 데이터의 "게시판") 메뉴의 "게시판"과 겹치므로 그 하위부터 표시
        if (rootlist.size() == 1 && !"Y".equals(rootlist.get(0).getBgused())) {
            rootlist = rootlist.get(0).getChildren();
        }
        removeEmptyFolder(rootlist);
        return rootlist;
    }

    /**
     * 사용하지 않는 게시판은 사용 중인 하위 게시판이 있을 때만 분류로 남긴다.
     */
    private void removeEmptyFolder(List<BoardGroupVO> list) {
        for (BoardGroupVO node : list) {
            removeEmptyFolder(node.getChildren());
        }
        list.removeIf(node -> !"Y".equals(node.getBgused()) && node.getChildren().isEmpty());
    }

    public void clearCache() {
        menuCache.clear();
        usedCache.clear();
        treeCache.clear();
        hiddenCache.clear();
    }
    
    /**
     * 게시판 저장.
     */
    public void insertBoardGroup(BoardGroupVO param) {
        if ("".equals(param.getBgparent())) {
            param.setBgparent(null);
        }
        if (param.getBgdept() == null || !param.getBgdept().matches("[YS]")) {
            param.setBgdept("N");
        }
            
        tx.executeWithoutResult(status -> {
            if (param.getBgno() == null || "".equals(param.getBgno())) {
                boardGroupMapper.insertBoardGroup(param);
            } else {
                boardGroupMapper.updateBoardGroup(param);
            }
            boardGroupMapper.deleteBoardAuthList(param.getBgno());
            if ("S".equals(param.getBgdept())) {
                insertAuth(param.getBgno(), "D", param.getAuthdepts());
                insertAuth(param.getBgno(), "U", param.getAuthusers());
            }
        });
        clearCache();
    }
 
    private void insertAuth(String bgno, String type, String targets) {
        for (String target : (targets == null ? "" : targets).split(",")) {
            if (target.matches("\\d{1,9}")) {
                boardGroupMapper.insertBoardAuth(new Field3VO(bgno, type, target));
            }
        }
    }

    public BoardGroupVO selectBoardGroupOne(String param) {
        return boardGroupMapper.selectBoardGroupOne(param);
    }

    public void deleteBoardGroup(String param) {
        boardGroupMapper.deleteBoardGroup(param);
        clearCache();
    }
    
}
