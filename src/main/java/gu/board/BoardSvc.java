package gu.board;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import gu.admin.board.BoardGroupSvc;
import gu.admin.board.BoardGroupVO;
import gu.common.Field3VO;
import gu.common.FileVO;
import gu.common.UserError;
import gu.etc.AlertSvc;

@Service
public class BoardSvc {

    private final BoardMapper boardMapper;    
    private final BoardGroupSvc boardGroupSvc;
    private final AlertSvc alertSvc;

    public BoardSvc(BoardMapper boardMapper, BoardGroupSvc boardGroupSvc, AlertSvc alertSvc) {
        this.boardMapper = boardMapper;
        this.boardGroupSvc = boardGroupSvc;
        this.alertSvc = alertSvc;
    }

    /** 
     * 게시판 정보 (그룹).
     */
    public BoardGroupVO selectUsedBoardGroupOne(String param, String userno) {
        return selectUsedBoardGroupList(userno).stream().filter(bg -> bg.getBgno().equals(param)).findFirst().orElse(null);
    }

    /** 
     * 사용 중이고 볼 수 있는 게시판 목록.
     */
    public List<BoardGroupVO> selectUsedBoardGroupList(String userno) {
        Set<String> hidden = boardGroupSvc.selectHiddenGroups(userno);
        return boardGroupSvc.selectUsedBoardGroupList().stream().filter(bg -> !hidden.contains(bg.getBgno())).toList();
    }
    
    /** ------------------------------------------
     * 게시판.
     */
    public Integer selectBoardCount(BoardSearchVO param) {
        return boardMapper.selectBoardCount(param);
    }
    
    public List<?> selectBoardList(BoardSearchVO param) {
        return boardMapper.selectBoardList(param);
    }
    
    public List<?> selectNoticeList(BoardSearchVO param) {
        return boardMapper.selectNoticeList(param);
    }
    
    /**
     * 글 저장.
     */
    @Transactional
    public void insertBoard(BoardVO param, List<FileVO> fileList, String[] fileno) {
        if (param.getBrdno() == null || "".equals(param.getBrdno())) {
            boardMapper.insertBoard(param);
        } else {
            boardMapper.updateBoard(param);
        }
        
        if (fileno != null) {
            Map<String, Object> fparam = new HashMap<String, Object>();
            fparam.put("brdno", param.getBrdno());
            fparam.put("fileno", fileno);
            boardMapper.deleteBoardFile(fparam);
        }
        
        for (FileVO f : fileList) {
            f.setParentPK(param.getBrdno());
            boardMapper.insertBoardFile(f);
        }
    }
 
    public BoardVO selectBoardOne(Field3VO param) {
        return boardMapper.selectBoardOne(param);
    }

    /**
     * 게시판 수정/삭제 권한 확인. 
     */
    public String selectBoardAuth(BoardVO param) {
        return boardMapper.selectBoardAuth(param);
    }
    
    public void updateBoardRead(Field3VO param) {
        boardMapper.updateBoardRead(param);
    }
    
    public void deleteBoardOne(BoardVO param) {
        boardMapper.deleteBoardOne(param);
    }

    /**
     * 좋아요저장. 이미 눌렀으면 무시한다.
     */
    @Transactional
    public void insertBoardLike(Field3VO param) {
        boardMapper.selectBoardLock(param.getField1());     // 동시에 누르면 외래키의 잠금 때문에 교착 상태가 된다
        if (boardMapper.insertBoardLike(param) > 0) {
            boardMapper.updateBoardLikeCount(param);
        }
    }

    public List<?> selectBoardFileList(String param) {
        return boardMapper.selectBoardFileList(param);
    }
    
    /* =============================================================== 임시저장, 예약, 필독 */

    public List<BoardVO> selectBoardTempList(String userno) {
        return boardMapper.selectBoardTempList(userno);
    }

    public List<BoardVO> selectBoardReserveList(String userno) {
        return boardMapper.selectBoardReserveList(userno);
    }

    /**
     * 글을 읽어야 하는 사용자. field1: 사용자번호, field2: 이름, field3: 읽은 일시
     */
    public List<Field3VO> selectBoardReaderList(String brdno) {
        return boardMapper.selectBoardReaderList(brdno);
    }

    /**
     * 게시된 필독 글을 알린다. 예약한 글은 게시 시각이 지난 뒤에 알린다.
     */
    @Scheduled(cron = "20 * * * * *")
    public void alertMust() {
        for (BoardVO board : boardMapper.selectBoardMustList()) {
            if (boardMapper.updateBoardMustDone(board.getBrdno()) > 0) {
                alertUnread(board);
            }
        }
    }

    /**
     * 아직 읽지 않은 사람에게 알리고 그 수를 반환한다.
     */
    public int alertUnread(BoardVO board) {
        List<String> users = selectBoardReaderList(board.getBrdno()).stream().filter(user -> user.getField3() == null).map(Field3VO::getField1).toList();
        alertSvc.insertAlert(users, "필독", board.getBrdtitle(), "boardRead?bgno=" + board.getBgno() + "&brdno=" + board.getBrdno(), board.getUserno());
        return users.size();
    }

    /**
     * 새 댓글을 글쓴이와 댓글을 쓴 사람에게 바로 표시한다. 저장된 알림 목록은 댓글을 직접 조회해서 만든다.
     */
    public void pushReply(BoardVO board, String userno, String usernm) {
        List<String> users = boardMapper.selectBoardReplyUsers(board.getBrdno()).stream().filter(no -> !no.equals(userno)).toList();
        if (!users.isEmpty()) {
            alertSvc.push(users, "댓글", usernm + "님의 댓글: " + board.getBrdtitle(), "boardRead?bgno=" + board.getBgno() + "&brdno=" + board.getBrdno());
        }
    }

    /* =============================================================== */
    public List<?> selectBoardReplyList(String param) {
        return boardMapper.selectBoardReplyList(param);
    }
    
    /**
     * 댓글 저장. 
     */
    @Transactional
    public BoardReplyVO insertBoardReply(BoardReplyVO param) {
        if (param.getReno() != null && !"".equals(param.getReno())) {
            boardMapper.updateBoardReply(param);
            return boardMapper.selectBoardReplyOne(param.getReno());
        }
        if (param.getReparent() != null) {
            BoardReplyVO replyInfo = boardMapper.selectBoardReplyParent(param.getReparent());
            if (replyInfo == null || !replyInfo.getBrdno().equals(param.getBrdno())) {     // 다른 글의 댓글에는 답글을 달 수 없다
                throw new UserError("답글을 달 댓글이 없습니다.");
            }
            param.setRedepth(replyInfo.getRedepth());
            param.setReorder(replyInfo.getReorder() + 1);
            boardMapper.updateBoardReplyOrder(replyInfo);
            boardMapper.insertBoardReply(param);
        } else {
            Integer reorder = boardMapper.selectBoardReplyMaxOrder(param.getBrdno());
            param.setRedepth("0");
            param.setReorder(reorder);
            boardMapper.insertBoardReply(param);
            boardMapper.updateBoardReplyRoot(param.getReno());     // 최상위 댓글의 부모는 자신
        }
        return boardMapper.selectBoardReplyOne(param.getReno());
    }   
    
    /**
     * 댓글 수정/삭제 권한 확인. 
     */
    public String selectBoardReplyAuth(BoardReplyVO param) {
        return boardMapper.selectBoardReplyAuth(param);
    }
    
    /**
     * 댓글 삭제.
     * 자식 댓글이 있으면 삭제 안됨. 
     */
    @Transactional
    public boolean deleteBoardReply(BoardReplyVO param) {
        Integer cnt = boardMapper.selectBoardReplyChild(param.getReno());
        
        if ( cnt > 0) {
            return false;
        }
        
        boardMapper.updateBoardReplyOrderOnDelete(param);
        boardMapper.deleteBoardReply(param);
        
        return true;
    }    
}
