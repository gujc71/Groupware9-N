package gu.admin.board;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import gu.common.TreeMaker;

@Controller
public class BoardGroupCtr {

    private final BoardGroupSvc boardGroupSvc;

    public BoardGroupCtr(BoardGroupSvc boardGroupSvc) {
        this.boardGroupSvc = boardGroupSvc;
    }
    
    /**
     * 리스트.
     */
    @GetMapping("/adminBoardGroupList")
       public String boardGroupList(HttpServletRequest request, ModelMap modelMap) {
        List<?> listview   = boardGroupSvc.selectBoardGroupList();

        TreeMaker tm = new TreeMaker();
        String treeStr = tm.makeTreeByHierarchy(listview);
        
        modelMap.addAttribute("treeStr", treeStr);
        
        return "admin/board/BoardGroupList";
    }
    
    /**
     * 게시판 그룹 쓰기.
     */ 
    @PostMapping("/adminBoardGroupSave")
    @ResponseBody
    public BoardGroupVO boardGroupSave(@Valid BoardGroupVO boardGroupInfo) {
        
        boardGroupSvc.insertBoardGroup(boardGroupInfo);
        return boardGroupInfo;
    }

    /**
     * 게시판 그룹 읽기.
     */
    @GetMapping("/adminBoardGroupRead")
    @ResponseBody
    public BoardGroupVO boardGroupRead(HttpServletRequest request) {
        
        String bgno = request.getParameter("bgno");
        
        BoardGroupVO boardGroupInfo = boardGroupSvc.selectBoardGroupOne(bgno);

        return boardGroupInfo;
    }
    
    /**
     * 게시판 그룹 삭제.
     */
    @PostMapping("/adminBoardGroupDelete")
    @ResponseBody
    public String boardGroupDelete(HttpServletRequest request) {
        
        String bgno = request.getParameter("bgno");
        
        boardGroupSvc.deleteBoardGroup(bgno);
        return "OK";
    }

}
