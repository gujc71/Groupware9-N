package gu.admin.sign;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import tools.jackson.core.JacksonException;

import gu.common.CommonUtil;
import gu.common.SearchVO;
import gu.etc.EtcSvc;
import gu.sign.SignFields;

@Controller 
public class SignDocTypeCtr {

    private final SignDocTypeSvc signDocTypeSvc;
    
    private final EtcSvc etcSvc;

    public SignDocTypeCtr(SignDocTypeSvc signDocTypeSvc, EtcSvc etcSvc) {
        this.signDocTypeSvc = signDocTypeSvc;
        this.etcSvc = etcSvc;
    } 
    
    static final Logger LOGGER = LoggerFactory.getLogger(SignDocTypeCtr.class);
    
    /**
     * 리스트.
     */
    @GetMapping("/adminSignDocTypeList")
    public String signDocTypeList(HttpServletRequest request, SearchVO searchVO, ModelMap modelMap) {
        searchVO.pageCalculate( signDocTypeSvc.selectSignDocTypeCount(searchVO) ); // startRow, endRow
        List<?> listview  = signDocTypeSvc.selectSignDocTypeList(searchVO);
        
        modelMap.addAttribute("searchVO", searchVO);
        modelMap.addAttribute("listview", listview);
        
        return "admin/sign/SignDocTypeList";
    }
    
    /** 
     * 쓰기. 
     */
    @GetMapping("/adminSignDocTypeForm")
    public String signDocTypeForm(HttpServletRequest request, SignDocTypeVO signInfo, ModelMap modelMap) {
        // 개별 작업
        if (signInfo.getDtno() != null && !"".equals(signInfo.getDtno())) {
            signInfo = signDocTypeSvc.selectSignDocTypeOne(signInfo.getDtno());
        
            modelMap.addAttribute("signInfo", signInfo);
            modelMap.addAttribute("autoLineList", signDocTypeSvc.selectAutoLineList(signInfo.getDtno()));
        }
        modelMap.addAttribute("posList", etcSvc.selectClassCode("3"));
        
        return "admin/sign/SignDocTypeForm";
    }
    
    /**
     * 저장.
     */
    @PostMapping("/adminSignDocTypeSave")
    public String signDocTypeSave(HttpServletRequest request, @Valid SignDocTypeVO signInfo, ModelMap modelMap) {
    	
        signInfo.setDtpathlock("Y".equals(signInfo.getDtpathlock()) ? "Y" : "N");
        signInfo.setDtdeptopen("Y".equals(signInfo.getDtdeptopen()) ? "Y" : "N");
        signInfo.setDtarbpos(cleanPos(signInfo.getDtarbpos()));
        try {
            signInfo.setDtfields(SignFields.check(signInfo.getDtfields()));
            List<SignFieldVO> fields = SignFields.parse(signInfo.getDtfields());
            boolean amount = SignFields.findRole(fields, SignFields.AMOUNT) != null;
            boolean vacation = SignFields.findRole(fields, SignFields.VACATION) != null;
            signInfo.setDtkind(vacation ? "V" : amount ? "E" : "R".equals(signInfo.getDtkind()) ? "R" : "G");
            List<SignAutoLineVO> lines = parseAutoLine(signInfo.getAutoline());
            if (!amount && lines.stream().anyMatch(line -> line.getMinamount() != null)) {
                throw new IllegalArgumentException("자동 결재선에 금액 조건을 사용하려면 입력항목 하나의 용도를 '결재 금액'으로 지정해 주세요.");
            }
            signDocTypeSvc.insertSignDocType(signInfo, lines);
        } catch (IllegalArgumentException ex) {
            modelMap.addAttribute("msg", ex.getMessage());
            return "common/message";
        }

        modelMap.addAttribute("url", "adminSignDocTypeList");
        return "common/formClose";
    }

    /**
     * 입력항목 확인. 미리보기용 Ajax. 잘못되었으면 msg
     */
    @PostMapping("/adminSignFieldCheck")
    @ResponseBody
    public Map<String, ?> signFieldCheck(String dtfields) {
        try {
            return Map.of("fields", SignFields.check(dtfields));
        } catch (IllegalArgumentException ex) {
            return Map.of("msg", ex.getMessage());
        }
    }

    /**
     * 자동 결재선(JSON)을 목록으로 변환. 잘못된 줄이 있으면 IllegalArgumentException
     */
    private List<SignAutoLineVO> parseAutoLine(String json) {
        List<SignAutoLineVO> list = new ArrayList<SignAutoLineVO>();
        if (json == null || "".equals(json)) {
            return list;
        }
        SignAutoLineVO[] lines;
        try {
            lines = CommonUtil.MAPPER.readValue(json, SignAutoLineVO[].class);
        } catch (JacksonException ex) {
            throw new IllegalArgumentException("자동 결재선을 확인해 주세요.");
        }
        for (SignAutoLineVO line : lines) {
            boolean user = "U".equals(line.getAltarget());
            if (line.getAltarget() == null || !line.getAltarget().matches("[DPTU]") || line.getSstype() == null || !line.getSstype().matches("[1-5]")
                    || (user && (line.getUserno() == null || !line.getUserno().matches("\\d{1,9}")))) {
                throw new IllegalArgumentException("자동 결재선의 대상과 종류를 확인해 주세요.");
            }
            if (!user) {
                line.setUserno(null);
            }
            String amount = line.getMinamount() == null ? "" : line.getMinamount().replaceAll("[,\\s]", "");
            if (!amount.matches("\\d{0,12}")) {
                throw new IllegalArgumentException("자동 결재선의 금액을 확인해 주세요.");
            }
            line.setMinamount("".equals(amount) ? null : amount);
            line.setMaxpos(cleanPos(line.getMaxpos()));
            list.add(line);
        }
        return list;
    }

    private String cleanPos(String pos) {
        return pos != null && pos.matches("\\d{2}") ? pos : null;
    }

    /**
     * 삭제.
     */
    @PostMapping("/adminSignDocTypeDelete")
    public String signDocTypeDelete(HttpServletRequest request, SignDocTypeVO signVO, ModelMap modelMap) {

        signDocTypeSvc.deleteSignDocType(signVO);
        
        modelMap.addAttribute("url", "adminSignDocTypeList");
        modelMap.addAttribute("deleted", true);
        return "common/formClose";
    }
   
}
