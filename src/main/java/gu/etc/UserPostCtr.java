package gu.etc;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;

import gu.board.BoardSearchVO;

@Controller
public class UserPostCtr {

    private final EtcSvc etcSvc;

    public UserPostCtr(EtcSvc etcSvc) {
        this.etcSvc = etcSvc;
    }
    
    /**
     * alert 리스트 전체.
     */
    @GetMapping("/userPostList")
    public String userPostList(HttpServletRequest request, BoardSearchVO searchVO, ModelMap modelMap) {
        String userno = request.getParameter("userno");
        searchVO.setSearchExt1(userno);
        searchVO.setUserno(request.getSession().getAttribute("userno").toString());
        
        searchVO.pageCalculate( etcSvc.selectUserPostCount(searchVO) ); // startRow, endRow
        
        List<?> listview   = etcSvc.selectUserPostList(searchVO);

        modelMap.addAttribute("listview", listview);
        modelMap.addAttribute("searchVO", searchVO);
        
        return "etc/userPostList";
    }

    
}
