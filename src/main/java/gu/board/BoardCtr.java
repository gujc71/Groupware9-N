package gu.board;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import gu.admin.board.BoardGroupSvc;
import gu.admin.board.BoardGroupVO;
import gu.board.BoardReplyVO;
import gu.board.BoardSvc;
import gu.board.BoardVO;
import gu.common.CommonUtil;
import gu.common.Field3VO;
import gu.common.FileUtil;
import gu.common.FileVO;
import gu.common.TreeMaker;
import gu.common.UserError;
import gu.etc.EtcSvc;

@Controller 
public class BoardCtr {

    private final BoardSvc boardSvc;
    
    private final BoardGroupSvc boardGroupSvc;
    
    private final EtcSvc etcSvc;

    public BoardCtr(BoardSvc boardSvc, BoardGroupSvc boardGroupSvc, EtcSvc etcSvc) {
        this.boardSvc = boardSvc;
        this.boardGroupSvc = boardGroupSvc;
        this.etcSvc = etcSvc;
    }    
    
    static final Logger LOGGER = LoggerFactory.getLogger(BoardCtr.class);
    
    /**
     * 리스트.
     */
    @GetMapping("/boardList")
    public String boardList(HttpServletRequest request, BoardSearchVO searchVO, ModelMap modelMap) {
        String userno = request.getSession().getAttribute("userno").toString();
        
        searchVO.setUserno(userno);
        
        if (searchVO.getBgno() != null && !"".equals(searchVO.getBgno())) {
            BoardGroupVO boardGroupInfo = boardSvc.selectUsedBoardGroupOne(searchVO.getBgno(), userno);
            if (boardGroupInfo == null) { 
                return "board/BoardGroupFail";
            }
            modelMap.addAttribute("boardGroupInfo", boardGroupInfo);
        }
        
        List<?> noticeList  = boardSvc.selectNoticeList(searchVO);

        searchVO.pageCalculate( boardSvc.selectBoardCount(searchVO) ); // startRow, endRow
        List<?> listview  = boardSvc.selectBoardList(searchVO);
        
        modelMap.addAttribute("searchVO", searchVO);
        modelMap.addAttribute("listview", listview);
        modelMap.addAttribute("noticeList", noticeList);
        
        if (searchVO.getBgno() == null || "".equals(searchVO.getBgno())) {
            modelMap.addAttribute("canWrite", !selectWritableGroupList(request).isEmpty());
            return "board/BoardListAll";
        }
        return "board/BoardList";
    }
    
    /** 
     * 글 쓰기. 
     */
    @GetMapping("/boardForm")
    public String boardForm(HttpServletRequest request, ModelMap modelMap) {
        String userno = request.getSession().getAttribute("userno").toString();
        
        String bgno = request.getParameter("bgno");
        String brdno = request.getParameter("brdno");
        boolean canMove = brdno == null;      // 새 글과 임시저장한 글은 게시판을 선택할 수 있다
        
        if (brdno != null) {
            BoardVO boardInfo = boardSvc.selectBoardOne(new Field3VO(brdno, userno, null));
            if (boardInfo == null || !userno.equals(boardInfo.getUserno())) {
                return "common/noAuth";
            }
            List<?> listview = boardSvc.selectBoardFileList(brdno);
        
            modelMap.addAttribute("boardInfo", boardInfo);
            modelMap.addAttribute("listview", listview);
            bgno = boardInfo.getBgno();
            canMove = boardInfo.isTemp();
        }
        if (bgno != null && !"".equals(bgno)) {
            BoardGroupVO boardGroupInfo = boardSvc.selectUsedBoardGroupOne(bgno, userno);
            boolean writable = boardGroupInfo != null && canWrite(request, boardGroupInfo);
            if (!writable && (brdno == null || !canMove)) {
                return boardGroupInfo == null ? "board/BoardGroupFail" : "common/noAuth";
            }
            if (writable) {     // 임시저장한 뒤에 쓸 수 없게 된 게시판이면 다시 선택한다
                modelMap.addAttribute("bgno", bgno);
                modelMap.addAttribute("boardGroupInfo", boardGroupInfo);
            }
        }
        if (canMove) {
            List<BoardGroupVO> writableGroupList = selectWritableGroupList(request);
            if (writableGroupList.isEmpty()) {
                return "common/noAuth";
            }
            modelMap.addAttribute("writableGroupList", writableGroupList);
        }
        
        return "board/BoardForm";
    }

    /**
     * 글을 쓸 수 있는 게시판 목록.
     */
    private List<BoardGroupVO> selectWritableGroupList(HttpServletRequest request) {
        return boardSvc.selectUsedBoardGroupList(request.getSession().getAttribute("userno").toString()).stream().filter(bg -> canWrite(request, bg)).toList();
    }
    
    /**
     * 부서장 또는 관리자.
     */
    private boolean isManager(HttpServletRequest request) {
        Object role = request.getSession().getAttribute("userrole");
        return "A".equals(role) || "M".equals(role);
    }

    /**
     * 글쓰기 권한: 일반 직원은 등록 가능한 게시판만.
     */
    private boolean canWrite(HttpServletRequest request, BoardGroupVO boardGroupInfo) {
        return "N".equals(boardGroupInfo.getBgreadonly()) || isManager(request);
    }

    /**
     * 글 저장.
     */
    @PostMapping("/boardSave")
    public String boardSave(HttpServletRequest request, @Valid BoardVO boardInfo, ModelMap modelMap) {
        String userno = request.getSession().getAttribute("userno").toString();
        boardInfo.setUserno(userno);
        boardInfo.setBrdtemp(boardInfo.isTemp() ? "Y" : "N");

        if (boardInfo.getBrdno() != null && !"".equals(boardInfo.getBrdno())) {    // check auth for update
            String chk = boardSvc.selectBoardAuth(boardInfo);
            BoardVO old = boardSvc.selectBoardOne(new Field3VO(boardInfo.getBrdno(), userno, null));
            if (chk == null || old == null) {
                return "common/noAuth";
            }
            if (!old.isTemp()) {
                boardInfo.setBgno(old.getBgno());     // 게시한 뒤에는 게시판을 바꿀 수 없다
                boardInfo.setBrdtemp("N");
            }
        }
        
        BoardGroupVO boardGroupInfo = boardSvc.selectUsedBoardGroupOne(boardInfo.getBgno(), userno);
        if (boardGroupInfo == null || !canWrite(request, boardGroupInfo)) {
            return "common/noAuth";
        }
        // 상단 고정(공지)은 부서장과 관리자만 가능
        if (!isManager(request) || !"Y".equals(boardGroupInfo.getBgnotice())) {
            boardInfo.setBrdnotice(null);
        }
        boolean notice = "Y".equals(boardInfo.getBrdnotice());
        boardInfo.setNoticestart(notice ? checkDate(boardInfo.getNoticestart()) : null);
        boardInfo.setNoticeend(notice ? checkDate(boardInfo.getNoticeend()) : null);
        if (boardInfo.getNoticestart() != null && boardInfo.getNoticeend() != null && boardInfo.getNoticestart().compareTo(boardInfo.getNoticeend()) > 0) {
            throw new UserError("공지 종료일이 시작일보다 빠릅니다.");
        }
        boardInfo.setBrdmust(isManager(request) && "Y".equals(boardInfo.getBrdmust()) ? "Y" : "N");
        if (boardInfo.getOpendate() == null || "".equals(boardInfo.getOpendate())) {
            boardInfo.setOpendate(null);
        } else {
            try {       // 지난 시각이면 바로 게시한다
                boardInfo.setOpendate(LocalDateTime.parse(boardInfo.getOpendate()).isAfter(LocalDateTime.now()) ? boardInfo.getOpendate() : null);
            } catch (DateTimeException ex) {
                throw new UserError("예약 일시를 확인해 주세요.");
            }
        }

        String[] fileno = request.getParameterValues("fileno");
        FileUtil fs = new FileUtil();
        List<FileVO> fileList = fs.saveAllFiles(boardInfo.getUploadfile());

        boardSvc.insertBoard(boardInfo, fileList, fileno);

        modelMap.addAttribute("url", boardInfo.isTemp() ? "boardTempList" : "boardList?bgno=" + boardInfo.getBgno());
        return "common/formClose";
    }

    private static String checkDate(String date) {
        try {
            return date == null || "".equals(date) ? null : LocalDate.parse(date).toString();
        } catch (DateTimeException ex) {
            throw new UserError("공지 기간을 확인해 주세요.");
        }
    }

    /**
     * 임시저장한 내 글.
     */
    @GetMapping("/boardTempList")
    public String boardTempList(HttpServletRequest request, ModelMap modelMap) {
        modelMap.addAttribute("listview", boardSvc.selectBoardTempList(request.getSession().getAttribute("userno").toString()));
        return "board/BoardTempList";
    }

    /**
     * 예약한 내 글.
     */
    @GetMapping("/boardReserveList")
    public String boardReserveList(HttpServletRequest request, ModelMap modelMap) {
        modelMap.addAttribute("listview", boardSvc.selectBoardReserveList(request.getSession().getAttribute("userno").toString()));
        return "board/BoardReserveList";
    }

    /**
     * 필독 글을 읽은 사람과 읽지 않은 사람. 글쓴이와 관리자만
     */
    @GetMapping("/boardReaderList")
    public String boardReaderList(HttpServletRequest request, String brdno, ModelMap modelMap) {
        BoardVO boardInfo = getMustBoard(request, brdno);
        List<Field3VO> list = boardSvc.selectBoardReaderList(brdno);
        modelMap.addAttribute("boardInfo", boardInfo);
        modelMap.addAttribute("unreadList", list.stream().filter(user -> user.getField3() == null).toList());
        modelMap.addAttribute("readList", list.stream().filter(user -> user.getField3() != null).toList());
        return "board/BoardReaderList";
    }

    /**
     * 읽지 않은 사람에게 다시 알린다. Ajax
     */
    @PostMapping("/boardReaderSend")
    @ResponseBody
    public Map<String, ?> boardReaderSend(HttpServletRequest request, String brdno) {
        return Map.of("count", boardSvc.alertUnread(getMustBoard(request, brdno)));
    }

    private BoardVO getMustBoard(HttpServletRequest request, String brdno) {
        String userno = request.getSession().getAttribute("userno").toString();
        BoardVO boardInfo = boardSvc.selectBoardOne(new Field3VO(brdno, userno, null));
        if (boardInfo == null || "N".equals(boardInfo.getBrdmust()) || !boardInfo.isOpen()
                || (!userno.equals(boardInfo.getUserno()) && !"A".equals(request.getSession().getAttribute("userrole")))) {
            throw new UserError("필독으로 게시한 글의 작성자만 볼 수 있습니다.");
        }
        return boardInfo;
    }

    /**
     * 글 읽기.
     */
    @GetMapping("/boardRead")
    public String boardRead(HttpServletRequest request, ModelMap modelMap) {
        String userno = request.getSession().getAttribute("userno").toString();
        
        String bgno = request.getParameter("bgno");
        String brdno = request.getParameter("brdno");
        
        Field3VO f3 = new Field3VO(brdno, userno, null);
        
        BoardVO boardInfo = boardSvc.selectBoardOne(f3);
        if (boardInfo == null) {     // 삭제되었거나 다른 부서의 글
            return "common/noAuth";
        }
        if (boardInfo.isTemp()) {
            return "redirect:/boardForm?brdno=" + boardInfo.getBrdno();
        }
        boardSvc.updateBoardRead(f3);
        etcSvc.clearAlertCount(userno);     // 읽은 글의 알림은 바로 빠지도록
        List<?> listview = boardSvc.selectBoardFileList(brdno);
        List<?> replyList = boardSvc.selectBoardReplyList(brdno);

        BoardGroupVO boardGroupInfo = boardSvc.selectUsedBoardGroupOne(boardInfo.getBgno(), userno);
        if (boardGroupInfo == null) {
            return "board/BoardGroupFail";
        }
        
        modelMap.addAttribute("boardInfo", boardInfo);
        modelMap.addAttribute("listview", listview);
        modelMap.addAttribute("replyList", replyList);
        modelMap.addAttribute("bgno", bgno);
        modelMap.addAttribute("boardGroupInfo", boardGroupInfo);
        
        return "board/BoardRead";
    }
    
    /**
     * 글 삭제.
     */
    @PostMapping("/boardDelete")
    public String boardDelete(HttpServletRequest request, ModelMap modelMap) {
        String brdno = request.getParameter("brdno");
        String bgno = request.getParameter("bgno");
        String userno = request.getSession().getAttribute("userno").toString();

        BoardVO boardInfo = new BoardVO();        // check auth for delete
        boardInfo.setBrdno(brdno);
        boardInfo.setUserno(userno);
        String chk = boardSvc.selectBoardAuth(boardInfo);
        if (chk == null) {
            return "common/noAuth";
        }
        
        BoardVO old = boardSvc.selectBoardOne(new Field3VO(brdno, userno, null));
        boardSvc.deleteBoardOne(boardInfo);
        
        modelMap.addAttribute("url", old != null && old.isTemp() ? "boardTempList" : "boardList?bgno=" + bgno);
        modelMap.addAttribute("deleted", true);
        return "common/formClose";
    }

    /**
     * 게시판 트리. Ajax용.     
     */
    @GetMapping("/boardGroupTree")
       public void boardGroupTree(HttpServletResponse response, ModelMap modelMap) {
        List<?> listview   = boardGroupSvc.selectBoardGroupList();

        TreeMaker tm = new TreeMaker();
        String treeStr = tm.makeTreeByHierarchy(listview);
        
        response.setContentType("application/json;charset=UTF-8");
        try {
            response.getWriter().print(treeStr);
        } catch (IOException ex) {
            LOGGER.error("boardGroupTree", ex);
        }
        
    }
    
    /*===================================================================== */
    /**
     * 좋아요 저장.     
     */
    @PostMapping("/boardLikeSave")
    @ResponseBody
    public String boardLikeSave(HttpServletRequest request) {
        String brdno = request.getParameter("brdno");
        String userno = request.getSession().getAttribute("userno").toString();

        BoardVO boardInfo = boardSvc.selectBoardOne(new Field3VO(brdno, userno, null));
        if (boardInfo == null || boardInfo.isTemp()) {
            return "FailAuth";
        }
        boardSvc.insertBoardLike( new Field3VO(brdno, userno, null) );

        return "OK";
    }
        
    /*===================================================================== */
    
    /**
     * 댓글 저장.
     */
    @PostMapping("/boardReplySave")
    public String boardReplySave(HttpServletRequest request, HttpServletResponse response, @Valid BoardReplyVO boardReplyInfo, ModelMap modelMap) {
        String userno = request.getSession().getAttribute("userno").toString();
        boardReplyInfo.setUserno(userno);

        if (boardReplyInfo.getReno() != null && !"".equals(boardReplyInfo.getReno())) {    // check auth for update
            String chk = boardSvc.selectBoardReplyAuth(boardReplyInfo);
            if (chk == null) {
                CommonUtil.writeJson(response, "");
                return null;
            }
        }

        BoardVO boardInfo = boardSvc.selectBoardOne(new Field3VO(boardReplyInfo.getBrdno(), userno, null));
        if (boardInfo == null || boardInfo.isTemp()) {
            CommonUtil.writeJson(response, "");
            return null;
        }
        
        boolean isNew = boardReplyInfo.getReno() == null || "".equals(boardReplyInfo.getReno());
        boardReplyInfo = boardSvc.insertBoardReply(boardReplyInfo);
        if (isNew) {
            boardSvc.pushReply(boardInfo, userno, request.getSession().getAttribute("usernm").toString());
        }
        //boardReplyInfo.setRewriter(request.getSession().getAttribute("usernm").toString());

        modelMap.addAttribute("replyInfo", boardReplyInfo);
        
        return "board/BoardReplyItem";        
    }
    
    /**
     * 댓글 삭제.
     */
    @PostMapping("/boardReplyDelete")
    @ResponseBody
    public String boardReplyDelete(HttpServletRequest request, BoardReplyVO boardReplyInfo) {
        String userno = request.getSession().getAttribute("userno").toString();
        boardReplyInfo.setUserno(userno);

        if (boardReplyInfo.getReno() != null && !"".equals(boardReplyInfo.getReno())) {    // check auth for update
            String chk = boardSvc.selectBoardReplyAuth(boardReplyInfo);
            if (chk == null) {
                return "FailAuth";
            }
        }
        
        if (!boardSvc.deleteBoardReply(boardReplyInfo)) {
            return "Fail";
        } else {
            return "OK";
        }
    }
   
}
