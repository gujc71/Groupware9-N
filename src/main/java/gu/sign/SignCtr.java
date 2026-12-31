package gu.sign;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import gu.admin.sign.SignDocTypeSvc;
import gu.admin.sign.SignDocTypeVO;
import gu.common.FileUtil;
import gu.common.FileVO;
import gu.common.SearchVO;
import gu.etc.EtcSvc;

@Controller 
public class SignCtr {

    private final SignSvc signSvc;
    
    private final SignDocTypeSvc signDocTypeSvc;
    
    private final EtcSvc etcSvc;

    public SignCtr(SignSvc signSvc, SignDocTypeSvc signDocTypeSvc, EtcSvc etcSvc) {
        this.signSvc = signSvc;
        this.signDocTypeSvc = signDocTypeSvc;
        this.etcSvc = etcSvc;
    } 
    
    /**
     * 결제 받을 문서 리스트.
     */
    @GetMapping("/signDraftList")
    public String signDraftList(HttpServletRequest request, SignSearchVO searchVO, ModelMap modelMap) {
        setListAttribute(request, searchVO, modelMap);
        searchVO.pageCalculate( signSvc.selectSignDraftCount(searchVO) ); // startRow, endRow
        modelMap.addAttribute("listview", signSvc.selectSignDraftList(searchVO));
        
        return "sign/SignDraftList";
    }
    
    /**
     * 결제 할 문서 리스트.
     */
    @GetMapping("/signApprovalList")
    public String signApprovalList(HttpServletRequest request, SignSearchVO searchVO, ModelMap modelMap) {
        if (searchVO.getSearchExt1()==null || "".equals(searchVO.getSearchExt1())) searchVO.setSearchExt1("sign");
        setListAttribute(request, searchVO, modelMap);
        searchVO.pageCalculate( signSvc.selectSignApprovalCount(searchVO) ); // startRow, endRow
        modelMap.addAttribute("listview", signSvc.selectSignApprovalList(searchVO));
        
        return "sign/SignApprovalList";
    }

    /**
     * 참조/공람 문서 리스트.
     */
    @GetMapping("/signReferenceList")
    public String signReferenceList(HttpServletRequest request, SignSearchVO searchVO, ModelMap modelMap) {
        return signListView(request, searchVO, modelMap, "ref");
    }

    /**
     * 수신 문서 리스트: 우리 부서가 받은 문서.
     */
    @GetMapping("/signReceiveList")
    public String signReceiveList(HttpServletRequest request, SignSearchVO searchVO, ModelMap modelMap) {
        return signListView(request, searchVO, modelMap, "receive");
    }

    /**
     * 부서 문서 리스트: 우리 부서가 기안해서 완료된 문서 중 공개 양식.
     */
    @GetMapping("/signDeptList")
    public String signDeptList(HttpServletRequest request, SignSearchVO searchVO, ModelMap modelMap) {
        return signListView(request, searchVO, modelMap, "dept");
    }

    /**
     * 전체 문서 리스트: 관리자용.
     */
    @GetMapping("/adminSignDocList")
    public String adminSignDocList(HttpServletRequest request, SignSearchVO searchVO, ModelMap modelMap) {
        if (!isAdmin(request)) {
            return "common/noAuth";
        }
        return signListView(request, searchVO, modelMap, "all");
    }

    private String signListView(HttpServletRequest request, SignSearchVO searchVO, ModelMap modelMap, String kind) {
        searchVO.setSearchExt1(kind);
        setListAttribute(request, searchVO, modelMap);
        searchVO.pageCalculate( signSvc.selectSignDocViewCount(searchVO) ); // startRow, endRow
        modelMap.addAttribute("listview", signSvc.selectSignDocViewList(searchVO));
        
        return "sign/SignDocListView";
    }

    private void setListAttribute(HttpServletRequest request, SignSearchVO searchVO, ModelMap modelMap) {
        String userno = getUserno(request);
        searchVO.setUserno(userno);
        searchVO.clean();
        modelMap.addAttribute("searchVO", searchVO);
        List<?> typeList = signDocTypeSvc.selectSignDocTypeAll();
        modelMap.addAttribute("typeList", typeList);
        // 입력항목 검색: 양식을 지정했을 때만
        String kind = null;
        if (!isEmpty(searchVO.getSearchDtno()) && !isEmpty(searchVO.getSearchField())) {
            SignDocTypeVO docType = signDocTypeSvc.selectSignDocTypeOne(searchVO.getSearchDtno());
            kind = docType == null ? null : SignFields.searchKind(SignFields.parse(docType.getDtfields()), searchVO.getSearchField());
        }
        searchVO.cleanField(kind);
    }

    /** 
     * 기안하기. 
     */
    @GetMapping("/signDraftTypeSelect")
    public String signDraftTypeSelect(HttpServletRequest request, SearchVO searchVO, ModelMap modelMap) {
        List<?> listview  = signDocTypeSvc.selectSignDocTypeList(searchVO);
        
        modelMap.addAttribute("listview", listview);
        
        return "sign/SignDraftTypeSelect";
    }
    
    /**
     * 신규(dtno), 수정(docno), 재기안(copyno).
     */
    @GetMapping("/signDocForm")
    public String signDocForm(HttpServletRequest request, SignDocVO param, ModelMap modelMap) {
        String userno = getUserno(request);
        // 개별 작업
        List<String> removed = new ArrayList<String>();     // 결재선에서 제외된 사람
        List<String> missing = new ArrayList<String>();     // 자동 결재선에서 찾지 못한 사람
        SignDocVO signDocInfo;
        List<SignVO> signList = null;
        String fieldsJson;     // 현재 양식의 입력항목
        if (!isEmpty(param.getCopyno())) {      // 재기안
            signDocInfo = signSvc.selectSignDocOne(param.getCopyno());
            if (signDocInfo == null || !signSvc.isCopyable(signDocInfo, userno)) {
                return "common/noAuth";
            }
            SignDocTypeVO docType = signDocTypeSvc.selectSignDocTypeOne(signDocInfo.getDtno());
            if (docType == null) {
                modelMap.addAttribute("msg", "삭제된 양식이라 재기안할 수 없습니다. 새로 기안해 주세요.");
                return "common/message";
            }
            fieldsJson = docType.getDtfields();
            setRelated(signDocInfo.getDocno(), modelMap);
            signDocInfo.setCopyno(signDocInfo.getDocno());
            signDocInfo.setDocno(null);
            signDocInfo.setDttitle(docType.getDttitle());
            signList = signSvc.parseSignPath(signDocInfo.getDocsignpath(), userno, removed);
        } else if (isEmpty(param.getDocno())) {	// 신규
        	SignDocTypeVO docType = signDocTypeSvc.selectSignDocTypeOne(param.getDtno());
        	if (docType == null) {
        		return "redirect:/signDraftTypeSelect";
        	}
        	signDocInfo = new SignDocVO();
        	signDocInfo.setDtno(docType.getDtno());
        	signDocInfo.setDttitle(docType.getDttitle());
        	fieldsJson = docType.getDtfields();
        	signDocInfo.setDoccontents(docType.getDtcontents());
        	signDocInfo.setUserno(userno);
        	signList = signSvc.selectAutoPath(docType.getDtno(), userno, null, missing);
        	if (signList == null) {
        	    String lastPath = signSvc.selectSignPathLast(signDocInfo);
        	    signList = signSvc.parseSignPath(lastPath, userno, removed);
        	    if (!isEmpty(lastPath)) {
        	        modelMap.addAttribute("lastPath", signSvc.makeSignPath(signList));
        	    }
        	} else {
        	    modelMap.addAttribute("autoPath", signSvc.makeSignPath(signList));
        	}
        } else {								// 수정
            signDocInfo = signSvc.selectSignDocOne(param.getDocno());
            if (signDocInfo == null || !userno.equals(signDocInfo.getUserno()) || !isEditable(signDocInfo)) {
                return "common/noAuth";
            }
            fieldsJson = selectDocType(signDocInfo).getDtfields();
            setRelated(signDocInfo.getDocno(), modelMap);
            signList = signSvc.parseSignPath(signDocInfo.getDocsignpath(), userno, removed);
        }
        signDocInfo.setDocstatus("1");
    	// 사번, 이름, 기안/합의/결제/참조/병렬합의/공람, 직책
        signDocInfo.setDocsignpath(signSvc.makeSignPath(signList));

        modelMap.addAttribute("signDocInfo", signDocInfo);
        modelMap.addAttribute("fieldsJson", fieldsJson == null ? "[]" : fieldsJson);
        modelMap.addAttribute("fieldsver", SignFields.version(fieldsJson));
        modelMap.addAttribute("removed", String.join(", ", removed));
        modelMap.addAttribute("missing", String.join(", ", missing));
        
        return "sign/SignDocForm";
    }

    /**
     * 문서의 현재 양식. 삭제된 양식이면 문서에 저장된 입력항목을 사용한다.
     */
    private SignDocTypeVO selectDocType(SignDocVO doc) {
        SignDocTypeVO docType = signDocTypeSvc.selectSignDocTypeOne(doc.getDtno());
        if (docType == null) {
            docType = new SignDocTypeVO();
            docType.setDtno(doc.getDtno());
            docType.setDtfields(doc.getDocfields());
        }
        return docType;
    }

    private void setRelated(String docno, ModelMap modelMap) {
        modelMap.addAttribute("fileList", signSvc.selectSignFileList(docno));
        modelMap.addAttribute("receiveList", signSvc.selectSignReceive(docno));
    }

    /**
     * 금액에 맞는 자동 결재선. Ajax용. 규칙이 없으면 빈 값
     */
    @GetMapping("/signAutoPath")
    @ResponseBody
    public Map<String, ?> signAutoPath(HttpServletRequest request, SignDocVO signDocInfo) {
        List<SignVO> signList = signSvc.selectAutoPath(signDocInfo.getDtno(), getUserno(request), signDocInfo.getAmount(), new ArrayList<String>());
        return Map.of("path", signList == null ? "" : signSvc.makeSignPath(signList));
    }
    
    /**
     * 저장.
     */
    @PostMapping("/signDocSave")
    public String signDocSave(HttpServletRequest request, SignDocVO signDocInfo, 
            @RequestParam(value = "uploadfile", required = false) List<MultipartFile> uploadfile, 
            @RequestParam(value = "fileno", required = false) String[] fileno, ModelMap modelMap) {
        String userno = getUserno(request);
    	signDocInfo.setUserno(userno);

        SignDocTypeVO docType = null;
        if (isEmpty(signDocInfo.getDocno())) {
            docType = signDocTypeSvc.selectSignDocTypeOne(signDocInfo.getDtno());
        } else {    // 저장된 문서의 양식은 바꿀 수 없다.
            SignDocVO old = signSvc.selectSignDocOne(signDocInfo.getDocno());
            if (old != null && userno.equals(old.getUserno())) {
                signDocInfo.setDtno(old.getDtno());
                docType = selectDocType(old);
            }
        }
        if (docType == null) {
            return "common/noAuth";
        }

        try {
            List<FileVO> fileList = new FileUtil().saveAllFiles(uploadfile);
            signSvc.insertSignDoc(signDocInfo, docType, fileList, fileno);
        } catch (IllegalArgumentException ex) {
            modelMap.addAttribute("msg", ex.getMessage());
            return "common/message";
        }

        modelMap.addAttribute("url", "signDraftList");
        return "common/formClose";
    }

    /**
     * 읽을 수 있는 문서. 없거나 권한이 없으면 null. 삭제된 문서는 관리자만
     */
    private SignDocVO selectReadable(HttpServletRequest request, String docno) {
        String userno = getUserno(request);
        SignDocVO doc = signSvc.selectSignDocOne(docno);
        if (doc == null) {
            return isAdmin(request) ? signSvc.selectSignDocDeleted(docno) : null;
        }
        return userno.equals(doc.getUserno()) || isAdmin(request) || signSvc.isRelated(docno, userno) ? doc : null;
    }

    /**
     * 읽기.
     */
    @GetMapping("/signDocRead")
    public String signDocRead(HttpServletRequest request, SignDocVO signDocVO, ModelMap modelMap) {
        String userno = getUserno(request);
        // 버전을 먼저 조회해야 그 사이에 바뀐 문서를 이전 내용으로 결재하지 않는다.
        String docver = signSvc.selectSignVersion(signDocVO.getDocno());
        SignDocVO signDocInfo = selectReadable(request, signDocVO.getDocno());
        if (signDocInfo == null) {
            return "common/noAuth";
        }
        String docno = signDocInfo.getDocno();
        signSvc.updateRead(docno, userno);

        List<SignVO> signList = signSvc.selectSign(docno);
        boolean live = !"Y".equals(signDocInfo.getDeleteflag());
        boolean progress = live && ("1".equals(signDocInfo.getDocstatus()) || "2".equals(signDocInfo.getDocstatus()));
        modelMap.addAttribute("signDocInfo", signDocInfo);
        modelMap.addAttribute("signList", signList);
        modelMap.addAttribute("refList", signSvc.selectSignRef(docno));
        modelMap.addAttribute("fieldList", SignFields.views(signDocInfo.getDocfields(), signDocInfo.getDocvalues()));
        modelMap.addAttribute("historyList", signSvc.selectSignHistory(docno));
        setRelated(docno, modelMap);
        modelMap.addAttribute("turn", live ? signSvc.selectSignTurn(docno, userno) : null);
        modelMap.addAttribute("docver", docver);
        modelMap.addAttribute("signerBlocked", signSvc.isSignerBlocked(docno));
        modelMap.addAttribute("copyable", live && signSvc.isCopyable(signDocInfo, userno));
        modelMap.addAttribute("canChangeLine", progress && isAdmin(request));
        modelMap.addAttribute("mydeptno", etcSvc.selectDeptno(userno));
        // 결재선 변경용: 아직 처리하지 않은 결재자
        modelMap.addAttribute("pendingPath", signSvc.makeSignPath(signList.stream()
                .filter(s -> !"0".equals(s.getSstype()) && "0".equals(s.getSsresult())).toList()));
        
        return "sign/SignDocRead";
    }

    /**
     * 인쇄용 화면. 본문을 iframe 없이 출력하므로 CSP로 스크립트와 style 태그를 막는다. (본문이 결재란을 바꿔 보이지 못하도록)
     */
    @GetMapping("/signDocPrint")
    public String signDocPrint(HttpServletRequest request, HttpServletResponse response, SignDocVO signDocVO, ModelMap modelMap) {
        SignDocVO signDocInfo = selectReadable(request, signDocVO.getDocno());
        if (signDocInfo == null) {
            return "common/noAuth";
        }
        response.setHeader("Content-Security-Policy", "default-src 'none'; img-src * data:; font-src 'self'; style-src-elem 'self'; style-src-attr 'unsafe-inline'; "
                + "base-uri 'none'; form-action 'none'; frame-ancestors 'self'");
        modelMap.addAttribute("signDocInfo", signDocInfo);
        modelMap.addAttribute("signList", signSvc.selectSign(signDocInfo.getDocno()));
        modelMap.addAttribute("refList", signSvc.selectSignRef(signDocInfo.getDocno()));
        modelMap.addAttribute("fieldList", SignFields.views(signDocInfo.getDocfields(), signDocInfo.getDocvalues()));
        setRelated(signDocInfo.getDocno(), modelMap);
        
        return "sign/SignDocPrint";
    }
    
    /**
     * 삭제. 결재 시작 전의 본인 문서 또는 관리자(사유 필수).
     */
    @PostMapping("/signDocDelete")
    public String signDocDelete(HttpServletRequest request, String docno, String comment, ModelMap modelMap) {
        SignDocVO signDocInfo = signSvc.selectSignDocOne(docno);
        try {
            if (!signSvc.deleteSignDoc(docno, getUserno(request), isAdmin(request), comment)) {
                return "common/noAuth";
            }
        } catch (IllegalArgumentException ex) {
            modelMap.addAttribute("msg", ex.getMessage());
            return "common/message";
        }
        
        boolean mine = signDocInfo != null && getUserno(request).equals(signDocInfo.getUserno());
        modelMap.addAttribute("url", mine ? "signDraftList" : "adminSignDocList");
        modelMap.addAttribute("deleted", true);
        return "common/formClose";
    }

    /**
     * 결재.
     */
    @PostMapping("/signApprovalSave")
    public String signApprovalSave(HttpServletRequest request, SignVO signInfo, ModelMap modelMap) {
        signInfo.setUserno(getUserno(request));
        try {
            if (!signSvc.updateSign(signInfo)) {
                modelMap.addAttribute("msg", "문서가 변경되었거나 결재할 차례가 아닙니다. 내용을 다시 확인해 주세요.");
                modelMap.addAttribute("url", "signDocRead?docno=" + signInfo.getDocno());
                return "common/message";
            }
        } catch (IllegalArgumentException ex) {
            modelMap.addAttribute("msg", ex.getMessage());
            return "common/message";
        }
        
        modelMap.addAttribute("url", "signApprovalList");
        return "common/formClose";
    }

    /**
     * 일괄 승인. doc: 문서번호:버전. 목록을 연 뒤에 바뀐 문서는 처리하지 않는다.
     */
    @PostMapping("/signApprovalBatch")
    public String signApprovalBatch(HttpServletRequest request, @RequestParam(value = "doc", required = false) String[] docs, ModelMap modelMap) {
        int done = 0;
        int total = docs == null ? 0 : docs.length;
        for (int i = 0; i < total; i++) {
            String[] arr = docs[i].split(":");
            if (arr.length != 2) {
                continue;
            }
            SignVO signInfo = new SignVO();
            signInfo.setUserno(getUserno(request));
            signInfo.setDocno(arr[0]);
            signInfo.setDocver(arr[1]);
            signInfo.setSsresult("1");
            if (signSvc.updateSign(signInfo)) {
                done++;
            }
        }
        modelMap.addAttribute("msg", done + "건을 승인했습니다." 
                + (done < total ? "\n" + (total - done) + "건은 문서가 변경되었거나 결재할 차례가 아니라서 처리하지 않았습니다." : ""));
        modelMap.addAttribute("url", "signApprovalList");
        return "common/message";
    }

    /**
     * 의견.
     */
    @PostMapping("/signCommentSave")
    public String signCommentSave(HttpServletRequest request, String docno, String comment, ModelMap modelMap) {
        if (selectReadable(request, docno) == null) {
            return "common/noAuth";
        }
        try {
            signSvc.insertSignComment(docno, getUserno(request), comment);
        } catch (IllegalArgumentException ex) {
            modelMap.addAttribute("msg", ex.getMessage());
            return "common/message";
        }
        return "redirect:/signDocRead?docno=" + Long.parseLong(docno);
    }

    /**
     * 재촉: 기안자가 지금 결재할 차례인 사람에게 다시 알린다.
     */
    @PostMapping("/signRemindSave")
    public String signRemindSave(HttpServletRequest request, String docno, ModelMap modelMap) {
        boolean done = signSvc.updateSignRemind(docno, getUserno(request));
        modelMap.addAttribute("msg", done ? "결재자에게 다시 알렸습니다." : "이미 알렸거나 결재가 끝난 문서입니다. 재촉은 하루에 한 번 할 수 있습니다.");
        modelMap.addAttribute("url", "signDocRead?docno=" + Long.parseLong(docno));
        return "common/message";
    }

    /**
     * 수신 문서 처리: 접수, 처리 완료, 반송.
     */
    @PostMapping("/signReceiveSave")
    public String signReceiveSave(HttpServletRequest request, SignReceiveVO param, ModelMap modelMap) {
        param.setUserno(getUserno(request));
        try {
            if (!signSvc.updateSignReceive(param)) {
                modelMap.addAttribute("msg", "이미 처리되었거나 처리할 수 없는 문서입니다.");
                modelMap.addAttribute("url", "signDocRead?docno=" + param.getDocno());
                return "common/message";
            }
        } catch (IllegalArgumentException ex) {
            modelMap.addAttribute("msg", ex.getMessage());
            return "common/message";
        }
        return "redirect:/signDocRead?docno=" + Long.parseLong(param.getDocno());
    }

    /**
     * 결재선 변경: 관리자용. 결재자의 퇴사 등으로 멈춘 문서를 처리한다.
     */
    @PostMapping("/signLineSave")
    public String signLineSave(HttpServletRequest request, SignDocVO param, String comment, ModelMap modelMap) {
        if (!isAdmin(request)) {
            return "common/noAuth";
        }
        try {
            signSvc.updateSignLine(param.getDocno(), param.getDocsignpath(), comment, getUserno(request));
        } catch (IllegalArgumentException ex) {
            modelMap.addAttribute("msg", ex.getMessage());
            return "common/message";
        }
        return "redirect:/signDocRead?docno=" + Long.parseLong(param.getDocno());
    }

    /**
     * 회수.
     */
    @PostMapping("/signDocCancel")
    public String signDocCancel(HttpServletRequest request, SignDocVO signDocVO, ModelMap modelMap) {
        signDocVO.setUserno(getUserno(request));
        if (!signSvc.updateSignDocCancel(signDocVO)) {
            modelMap.addAttribute("msg", "결재가 진행된 문서는 회수할 수 없습니다.");
            return "common/message";
        }
        
        modelMap.addAttribute("url", "signDraftList");
        return "common/formClose";
    }

    /**
     * 부재 설정.
     */
    @GetMapping("/signAbsenceList")
    public String signAbsenceList(HttpServletRequest request, ModelMap modelMap) {
        String userno = getUserno(request);
        modelMap.addAttribute("listview", signSvc.selectAbsenceList(userno));
        modelMap.addAttribute("deputyList", signSvc.selectDeputyList(userno));
        return "sign/SignAbsenceList";
    }

    @GetMapping("/signAbsenceForm")
    public String signAbsenceForm(HttpServletRequest request, ModelMap modelMap) {
        return "sign/SignAbsenceForm";
    }

    @PostMapping("/signAbsenceSave")
    public String signAbsenceSave(HttpServletRequest request, SignAbsenceVO param, ModelMap modelMap) {
        param.setUserno(getUserno(request));
        try {
            signSvc.insertAbsence(param);
        } catch (IllegalArgumentException ex) {
            modelMap.addAttribute("msg", ex.getMessage());
            return "common/message";
        }
        modelMap.addAttribute("url", "signAbsenceList");
        return "common/formClose";
    }

    @PostMapping("/signAbsenceDelete")
    public String signAbsenceDelete(HttpServletRequest request, SignAbsenceVO param) {
        param.setUserno(getUserno(request));
        signSvc.deleteAbsence(param);
        return "redirect:/signAbsenceList";
    }

    /**
     * 등록된 결재선. Ajax용.
     */
    @GetMapping("/signPathList")
    @ResponseBody
    public List<SignPathVO> signPathList(HttpServletRequest request) {
        return signSvc.selectSignPathList(getUserno(request));
    }

    @PostMapping("/signPathSave")
    @ResponseBody
    public String signPathSave(HttpServletRequest request, SignPathVO signPath) {
        String title = signPath.getSptitle() == null ? "" : signPath.getSptitle().trim();
        if ("".equals(title) || title.length() > 30) {
            return "결재선 이름은 30자 이내로 입력해 주세요.";
        }
        signPath.setSptitle(title);
        signPath.setUserno(getUserno(request));
        try {
            signSvc.saveSignPath(signPath);
            return "OK";
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    @PostMapping("/signPathDelete")
    @ResponseBody
    public String signPathDelete(HttpServletRequest request, SignPathVO signPath) {
        signPath.setUserno(getUserno(request));
        signSvc.deleteSignPath(signPath);
        return "OK";
    }

    private String getUserno(HttpServletRequest request) {
        return request.getSession().getAttribute("userno").toString();
    }

    private boolean isAdmin(HttpServletRequest request) {
        return "A".equals(request.getSession().getAttribute("userrole"));
    }

    private boolean isEditable(SignDocVO signDocInfo) {
        return "0".equals(signDocInfo.getDocstatus()) || "1".equals(signDocInfo.getDocstatus());
    }

    private boolean isEmpty(String str) {
        return str == null || "".equals(str);
    }
}
