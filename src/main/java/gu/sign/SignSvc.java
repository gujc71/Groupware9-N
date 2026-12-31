package gu.sign;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import gu.admin.organ.DepartmentVO;
import gu.admin.organ.UserMapper;
import gu.admin.sign.SignAutoLineVO;
import gu.admin.sign.SignDocTypeSvc;
import gu.admin.sign.SignDocTypeVO;
import gu.admin.sign.SignFieldVO;
import gu.attend.AttendSvc;
import gu.common.CommonUtil;
import gu.common.Field3VO;
import gu.common.FileVO;
import gu.etc.AlertSvc;
import gu.etc.EtcSvc;
import gu.member.UserVO;
import gu.schedule.ScheduleSvc;
import gu.schedule.ScheduleVO;

@Service
public class SignSvc {
    private static final Logger LOGGER = LoggerFactory.getLogger(SignSvc.class);
    static final int MAX_SIGNER = 10;      // 합의 + 결재
    static final int MAX_REF = 10;         // 참조 + 공람
    static final int MAX_RECEIVE = 10;     // 수신 부서
    static final int MAX_COMMENT = 1000;
    /** 결재자가 받은 지 이만큼 지나면 지연. 통계(StatSvc)와 지연 알림이 함께 쓴다 */
    public static final int DELAY_DAYS = 3;
    static final int REMIND_HOURS = 24;    // 기안자가 다시 재촉할 수 있을 때까지의 시간
    static final int MAX_VACATION = 366;   // 휴가 일수

    private final UserMapper userMapper;
    private final SignMapper signMapper;    
    private final TransactionTemplate tx;
    private final SignDocTypeSvc signDocTypeSvc;
    private final ScheduleSvc scheduleSvc;
    private final EtcSvc etcSvc;
    private final AlertSvc alertSvc;
    private final AttendSvc attendSvc;

    public SignSvc(UserMapper userMapper, SignMapper signMapper, PlatformTransactionManager txManager, SignDocTypeSvc signDocTypeSvc,
            ScheduleSvc scheduleSvc, EtcSvc etcSvc, AlertSvc alertSvc, AttendSvc attendSvc) {
        this.userMapper = userMapper;
        this.signMapper = signMapper;
        this.tx = readCommitted(txManager);
        this.signDocTypeSvc = signDocTypeSvc;
        this.scheduleSvc = scheduleSvc;
        this.etcSvc = etcSvc;
        this.alertSvc = alertSvc;
        this.attendSvc = attendSvc;
    }
    
    /**
     * 결제 받을 문서 리스트.
     */
    public Integer selectSignDraftCount(SignSearchVO param) {
        return signMapper.selectSignDraftCount(param);
    }
    
    public List<?> selectSignDraftList(SignSearchVO param) {
        return signMapper.selectSignDraftList(param);
    }
    
    /**
     * 결제 할 문서 리스트.
     */
    public Integer selectSignApprovalCount(SignSearchVO param) {
        return signMapper.selectSignApprovalCount(param);
    }
    
    public List<?> selectSignApprovalList(SignSearchVO param) {
        return signMapper.selectSignApprovalList(param);
    }
    
    /**
     * 참조/공람, 수신, 부서, 전체 문서 리스트.
     */
    public Integer selectSignDocViewCount(SignSearchVO param) {
        return signMapper.selectSignDocViewCount(param);
    }
    
    public List<?> selectSignDocViewList(SignSearchVO param) {
        return signMapper.selectSignDocViewList(param);
    }

    /* =============================================================== 작성 */

    /**
     * 저장. 사용자가 고칠 수 있는 오류는 IllegalArgumentException으로 알린다.
     * fileno: 삭제할(재기안이면 복사하지 않을) 첨부파일
     */
    public void insertSignDoc(SignDocVO param, SignDocTypeVO docType, List<FileVO> fileList, String[] fileno) {
        boolean submit = !"0".equals(param.getDocstatus());
        param.setDocstatus(submit ? "1" : "0");
        List<SignDocValueVO> values = checkFields(param, docType, submit);

        // 상신할 때는 결재할 수 없는 사람을 빼지 않고 오류로 알린다. 모르는 사이에 결재자가 줄어들면 안 된다.
        List<SignVO> signList = parseSignPath(param.getDocsignpath(), param.getUserno(), submit ? null : new ArrayList<String>());
        if (submit) {
            if (signList.stream().noneMatch(s -> isSigner(s))) {
                throw new IllegalArgumentException("결재자를 지정해 주세요.");
            }
            checkAutoPath(param, docType, signList);
        }
        param.setDocsignpath(makeSignPath(signList));
        Set<String> depts = parseDepts(param.getRecvdepts());

        tx.executeWithoutResult(status -> {
            boolean recall = false;
            boolean isNew = param.getDocno()==null || "".equals(param.getDocno());
            if (isNew) {
                param.setDocno(null);
                param.setOrgdocno(null);
                if (param.getCopyno() != null && !"".equals(param.getCopyno())) {
                    SignDocVO org = selectSignDocOne(param.getCopyno());
                    if (org == null || !isCopyable(org, param.getUserno())) {
                        throw new IllegalArgumentException("재기안할 수 없는 문서입니다.");
                    }
                    param.setOrgdocno(org.getDocno());
                }
                signMapper.insertSignDoc(param);
            } else {
                lock(param.getDocno());
                SignDocVO old = selectSignDocOne(param.getDocno());
                recall = old != null && "1".equals(old.getDocstatus()) && !submit;
                if (signMapper.updateSignDoc(param) == 0) {
                    throw new IllegalArgumentException("결재가 진행된 문서는 수정할 수 없습니다.");
                }
            }
            String docno = param.getDocno();
            signMapper.updateSignDocSnapshot(param);
            saveFiles(param, fileList, fileno);
            signMapper.deleteSignValue(docno);
            for (int i = 0; i < values.size(); i += 500) {
                signMapper.insertSignValue(Map.of("docno", docno, "list", values.subList(i, Math.min(i + 500, values.size()))));
            }

            signMapper.deleteSign(docno);
            signMapper.deleteSignRef(docno);
            signMapper.deleteSignReceive(docno);
            signMapper.deleteSignAlertUnread(docno);
            insertSignList(docno, signList, 0);
            for (String deptno : depts) {
                SignReceiveVO receive = new SignReceiveVO();
                receive.setDocno(docno);
                receive.setDeptno(deptno);
                signMapper.insertSignReceive(receive);
            }

            if (submit) {
                insertHistory(docno, param.getUserno(), "상신", null);
                signMapper.updateSignReceive(docno);
                alertWaiters(docno, param.getUserno());
                alert(docno, "참조", param.getUserno(), refUsers(signList, "3"));
            } else if (recall) {
                insertHistory(docno, param.getUserno(), "취소", null);
            }
        });
    }

    /**
     * 결재선 저장. 연속된 병렬합의는 같은 단계로 저장한다. 다음에 사용할 단계를 반환
     */
    private int insertSignList(String docno, List<SignVO> signList, int step) {
        String prev = null;
        for (SignVO sign : signList) {
            sign.setDocno(docno);
            if (isRef(sign)) {
                signMapper.insertSignRef(sign);
                continue;
            }
            if ("4".equals(sign.getSstype()) && "4".equals(prev)) {
                step--;
            }
            prev = sign.getSstype();
            sign.setSsstep(Integer.toString(step++));          // 기안자가 0단계
            sign.setSsresult("0".equals(sign.getSstype()) ? "1" : "0");
            signMapper.insertSign(sign);
        }
        return step;
    }

    private void saveFiles(SignDocVO param, List<FileVO> fileList, String[] fileno) {
        if (param.getOrgdocno() != null) {      // 재기안: 원래 문서의 첨부파일을 함께 사용
            Set<String> except = fileno == null ? Set.of() : new HashSet<String>(List.of(fileno));
            for (FileVO f : selectSignFileList(param.getOrgdocno())) {
                if (!except.contains(f.getFileno().toString())) {
                    f.setParentPK(param.getDocno());
                    signMapper.insertSignFile(f);
                }
            }
        } else if (fileno != null && fileno.length > 0) {
            Map<String, Object> fparam = new HashMap<String, Object>();
            fparam.put("docno", param.getDocno());
            fparam.put("fileno", fileno);
            signMapper.deleteSignFile(fparam);
        }
        for (FileVO f : fileList) {
            f.setParentPK(param.getDocno());
            signMapper.insertSignFile(f);
        }
    }

    /**
     * 재기안할 수 있는 문서: 본인이 기안해서 반려되었거나 완료된 문서.
     */
    public boolean isCopyable(SignDocVO doc, String userno) {
        return userno.equals(doc.getUserno()) && ("3".equals(doc.getDocstatus()) || "4".equals(doc.getDocstatus()));
    }

    /**
     * 입력항목을 확인해서 저장할 값(docvalues)을 만든다. 용도가 지정된 항목은 결재 금액, 휴가 기간에도 저장한다. 검색용 값을 반환
     */
    private List<SignDocValueVO> checkFields(SignDocVO param, SignDocTypeVO docType, boolean submit) {
        String json = docType.getDtfields() == null ? "[]" : docType.getDtfields();
        boolean changed = param.getFieldsver() != null && !SignFields.version(json).equals(param.getFieldsver());
        if (changed && submit) {
            throw new IllegalArgumentException("작성하는 동안 양식의 입력항목이 바뀌었습니다. 임시저장한 뒤 다시 열어서 확인하고 상신해 주세요.");
        }
        List<SignFieldVO> fields = SignFields.parse(json);
        Map<String, String> depts = new HashMap<String, String>();
        if (fields.stream().anyMatch(f -> "dept".equals(f.getType()))) {
            List<DepartmentVO> list = signMapper.selectSignDeptList();
            list.forEach(dept -> depts.put(dept.getDeptno(), dept.getDeptnm()));
        }
        Map<String, Object> values = SignFields.clean(fields, param.getDocvalues(), submit, changed, this::selectActiveUserName, depts::get);
        param.setDocfields(json);
        param.setDocvalues(CommonUtil.MAPPER.writeValueAsString(values));

        param.setAmount(null);
        SignFieldVO field = SignFields.findRole(fields, SignFields.AMOUNT);
        if (field != null && !SignFields.isBlank(values.get(field.getId()))) {
            String amount = values.get(field.getId()).toString();
            // 이 금액으로 결재선이 정해지므로 범위를 벗어난 값은 저장하지 않는다
            if (toAmount(amount) == null || (submit && field.isRequired() && "0".equals(amount))) {
                throw new IllegalArgumentException(field.getLabel() + ": 금액을 확인해 주세요.");
            }
            param.setAmount(amount);
        }

        param.setStartdate(null);
        param.setEnddate(null);
        field = SignFields.findRole(fields, SignFields.VACATION);
        List<String> dates = field == null ? List.of() : SignFields.strings(values.get(field.getId()));
        if (dates.size() == 2) {
            LocalDate start = toDate(dates.get(0));
            LocalDate end = toDate(dates.get(1));
            if (submit && start != null && end != null && start.plusDays(MAX_VACATION).isBefore(end)) {     // 완료되면 날짜마다 일정이 만들어진다
                throw new IllegalArgumentException(field.getLabel() + ": 휴가 기간은 1년을 넘을 수 없습니다.");
            }
            param.setStartdate(start == null ? null : start.toString());
            param.setEnddate(end == null ? null : end.toString());
        }
        return SignFields.indexValues(fields, values);
    }

    private String selectActiveUserName(String userno) {
        List<SignVO> users = signMapper.selectSignUser(List.of(userno));
        return users.isEmpty() ? null : users.get(0).getUsernm();
    }

    static LocalDate toDate(String str) {
        try {
            return str == null || "".equals(str) ? null : LocalDate.parse(str);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private BigDecimal toAmount(String amount) {
        String str = amount == null ? "" : amount.replaceAll("[,\\s]", "");
        return str.matches("\\d{1,12}") ? new BigDecimal(str) : null;
    }

    private Set<String> parseDepts(String recvdepts) {
        Set<String> ret = new LinkedHashSet<String>();
        for (String deptno : (recvdepts == null ? "" : recvdepts).split(",")) {
            if (deptno.matches("\\d{1,9}")) {
                ret.add(deptno);
            }
        }
        if (ret.size() > MAX_RECEIVE) {
            throw new IllegalArgumentException("수신 부서는 " + MAX_RECEIVE + "개까지 지정할 수 있습니다.");
        }
        return ret;
    }

    /**
     * 기본 격리 수준(REPEATABLE READ)은 알림을 지울 때 앞뒤 범위까지 잠가서, 여러 문서를 동시에 결재하면 교착 상태가 된다.
     */
    private static TransactionTemplate readCommitted(PlatformTransactionManager txManager) {
        TransactionTemplate ret = new TransactionTemplate(txManager);
        ret.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        return ret;
    }

    /**
     * 문서를 잠근다. 병렬합의자가 동시에 승인해도 순서대로 처리되도록 트랜잭션에서 가장 먼저 호출한다. 문서가 없으면 false
     */
    private boolean lock(String docno) {
        return signMapper.selectSignDocLock(docno) != null;
    }

    /* =============================================================== 결재선 */

    private boolean isSigner(SignVO sign) {
        return sign.getSstype().matches("[124]");
    }

    private boolean isRef(SignVO sign) {
        return sign.getSstype().matches("[35]");
    }

    private List<String> refUsers(List<SignVO> list, String sstype) {
        return list.stream().filter(s -> sstype.equals(s.getSstype())).map(SignVO::getUserno).toList();
    }

    /**
     * 결재경로 문자열(사번,이름,종류,직책||...)을 목록으로 변환.
     * 화면에서 받은 이름/직책은 쓰지 않고 DB에서 다시 조회하며, 기안자는 항상 맨 앞에 둔다. 중복은 제외한다.
     * 삭제되었거나 비활성인 사용자는 removed에 이름을 담고 제외한다. removed가 null이면 IllegalArgumentException
     */
    public List<SignVO> parseSignPath(String signpath, String userno, List<String> removed) {
        return parseSignPath(signpath, userno, removed, this::selectSignUsers);
    }

    /**
     * finder: 사번 목록으로 사용자를 찾는다. 요청하지 않은 사용자가 더 있어도 된다.
     */
    private List<SignVO> parseSignPath(String signpath, String userno, List<String> removed, Function<List<String>, Map<String, SignVO>> finder) {
        List<String> nos = new ArrayList<String>();
        Map<String, String> types = new HashMap<String, String>();
        Map<String, String> names = new HashMap<String, String>();
        nos.add(userno);
        types.put(userno, "0");

        int signer = 0;
        int ref = 0;
        for (String user : (signpath == null ? "" : signpath).split("\\|\\|")) { 
            String[] arr = user.split(","); // 사번, 이름, 기안/합의/결제/참조/병렬합의/공람, 직책
            if (arr.length < 3 || !arr[0].matches("\\d{1,9}") || !arr[2].matches("[1-5]") || types.containsKey(arr[0])) {
                continue;
            }
            nos.add(arr[0]);
            types.put(arr[0], arr[2]);
            names.put(arr[0], arr[1]);
            if (arr[2].matches("[35]")) {
                ref++;
            } else {
                signer++;
            }
        }
        if (signer > MAX_SIGNER || ref > MAX_REF) {
            throw new IllegalArgumentException("결재자는 " + MAX_SIGNER + "명, 참조자(공람 포함)는 " + MAX_REF + "명까지 지정할 수 있습니다.");
        }

        Map<String, SignVO> users = finder.apply(nos);
        List<SignVO> ret = new ArrayList<SignVO>();
        List<String> lost = new ArrayList<String>();
        for (String no : nos) {
            SignVO user = users.get(no);
            if (user != null) {
                user.setSstype(types.get(no));
                ret.add(user);
            } else if (!no.equals(userno)) {
                lost.add(names.get(no) == null || "".equals(names.get(no)) ? no : names.get(no));
            }
        }
        if (removed != null) {
            removed.addAll(lost);
        } else if (!lost.isEmpty()) {
            throw new IllegalArgumentException("결재선에 사용할 수 없는 계정이 있습니다: " + String.join(", ", lost) + ". 결재경로를 다시 지정해 주세요.");
        }
        return ret;
    }

    private Map<String, SignVO> selectSignUsers(List<String> nos) {
        Map<String, SignVO> users = new HashMap<String, SignVO>();
        List<SignVO> found = signMapper.selectSignUser(nos);
        for (SignVO user : found) {
            users.put(user.getUserno(), user);
        }
        return users;
    }

    /**
     * 결재경로 목록을 문자열로 변환.
     */
    public String makeSignPath(List<SignVO> signList) {
        StringBuilder sb = new StringBuilder();
        for (SignVO svo : signList) {
            sb.append(svo.getUserno()).append(",").append(svo.getUsernm().replaceAll("[,|]", " ")).append(",")
              .append(svo.getSstype()).append(",").append(svo.getUserpos() == null ? "" : svo.getUserpos()).append("||");
        }
        return sb.toString();
    }

    /**
     * 양식의 자동 결재선. 규칙이 없으면 null
     * missing: 부서장이 없는 등의 이유로 찾지 못한 결재자
     */
    public List<SignVO> selectAutoPath(String dtno, String userno, String amountStr, List<String> missing) {
        List<SignAutoLineVO> rules = signDocTypeSvc.selectAutoLineList(dtno);
        if (rules.isEmpty()) {
            return null;
        }
        UserVO drafter = userMapper.selectUserOne(userno);
        BigDecimal amount = toAmount(amountStr);
        List<String> managers = selectManagers(drafter == null ? null : drafter.getDeptno(), userno);
        String pos = drafter == null || drafter.getUserpos() == null ? "" : drafter.getUserpos();

        StringBuilder path = new StringBuilder();
        for (SignAutoLineVO rule : rules) {
            if (rule.getMinamount() != null && (amount == null || amount.compareTo(new BigDecimal(rule.getMinamount())) < 0)) {
                continue;
            }
            if (rule.getMaxpos() != null && pos.compareTo(rule.getMaxpos()) > 0) {
                continue;
            }
            String target;
            String label;
            if ("U".equals(rule.getAltarget())) {
                target = rule.getUserno();
                label = rule.getUsernm();
            } else if ("D".equals(rule.getAltarget())) {
                target = managers.get(0);
                label = "소속 부서장";
            } else if ("P".equals(rule.getAltarget())) {
                target = managers.stream().skip(1).filter(m -> m != null).findFirst().orElse(null);
                label = "상위 부서장";
            } else {
                target = managers.size() < 2 ? null : managers.get(managers.size() - 1);
                label = "최상위 부서장";
            }
            if (target == null) {
                missing.add(label);
            } else if (!target.equals(userno)) {        // 본인이 부서장이면 건너뛴다
                path.append(target).append(",").append(label == null ? "" : label).append(",").append(rule.getSstype()).append(",||");
            }
        }
        return parseSignPath(path.toString(), userno, missing);
    }

    /**
     * 소속 부서부터 최상위 부서까지의 부서장. 부서장이 없는 부서는 null. 최소 1개
     */
    private List<String> selectManagers(String deptno, String userno) {
        Map<String, DepartmentVO> depts = new HashMap<String, DepartmentVO>();
        List<DepartmentVO> list = signMapper.selectSignDeptList();
        for (DepartmentVO dept : list) {
            depts.put(dept.getDeptno(), dept);
        }
        List<String> ret = new ArrayList<String>();
        Set<String> visited = new HashSet<String>();
        for (DepartmentVO dept = depts.get(deptno); dept != null && visited.add(dept.getDeptno()); dept = depts.get(dept.getParentno())) {
            ret.add(dept.getManagerno());
        }
        if (ret.isEmpty()) {
            ret.add(null);
        }
        return ret;
    }

    /**
     * 결재선 고정 양식이면 자동 결재선의 결재자가 모두 같은 종류와 순서로 있어야 한다. 사이에 다른 결재자를 추가할 수는 있다.
     */
    private void checkAutoPath(SignDocVO param, SignDocTypeVO docType, List<SignVO> signList) {
        if (!"Y".equals(docType.getDtpathlock())) {
            return;
        }
        List<SignVO> auto = selectAutoPath(docType.getDtno(), param.getUserno(), param.getAmount(), new ArrayList<String>());
        if (auto == null) {
            return;
        }
        List<SignVO> required = auto.stream().filter(s -> isSigner(s)).toList();
        int inx = 0;
        for (SignVO sign : signList) {
            if (inx < required.size() && required.get(inx).getUserno().equals(sign.getUserno()) && required.get(inx).getSstype().equals(sign.getSstype())) {
                inx++;
            }
        }
        if (inx < required.size()) {
            throw new IllegalArgumentException("이 양식은 결재선이 정해져 있습니다. 다음 순서와 종류로 지정해 주세요: "
                    + String.join(" → ", required.stream().map(s -> s.getUsernm() + "(" + typeName(s.getSstype()) + ")").toList()));
        }
    }

    private String typeName(String sstype) {
        return "1".equals(sstype) ? "합의" : "4".equals(sstype) ? "병렬합의" : "결재";
    }

    /**
     * 결재선 변경(관리자). 아직 처리하지 않은 결재자를 새 결재선으로 바꾸고, 참조자는 추가한다.
     */
    public void updateSignLine(String docno, String signpath, String comment, String userno) {
        checkComment(comment, "변경 사유를 입력해 주세요.");
        tx.executeWithoutResult(status -> {
            SignDocVO doc = lock(docno) ? selectSignDocOne(docno) : null;
            if (doc == null || !isProgress(doc)) {
                throw new IllegalArgumentException("진행 중인 문서만 결재선을 변경할 수 있습니다.");
            }
            List<SignVO> newList = parseSignPath(signpath, doc.getUserno(), null).stream().filter(s -> !"0".equals(s.getSstype())).toList();
            if (newList.stream().noneMatch(s -> isSigner(s))) {
                throw new IllegalArgumentException("결재자를 지정해 주세요.");
            }
            int step = 0;
            for (SignVO done : selectSign(docno)) {
                if ("0".equals(done.getSsresult())) {
                    continue;
                }
                step = Math.max(step, Integer.parseInt(done.getSsstep()) + 1);
                if (newList.stream().anyMatch(s -> isSigner(s) && s.getUserno().equals(done.getUserno()))) {
                    throw new IllegalArgumentException(done.getUsernm() + "님은 이미 처리했으므로 다시 지정할 수 없습니다.");
                }
            }
            Set<String> oldRefs = new HashSet<String>(selectSignRef(docno).stream().map(SignVO::getUserno).toList());
            signMapper.deleteSignPending(docno);
            insertSignList(docno, newList, step);
            doc.setDocstep(Integer.toString(step));
            signMapper.updateSignDocStatus(doc);
            insertHistory(docno, userno, "결재선 변경", comment);
            startStep(docno, userno);
            alert(docno, "참조", userno, refUsers(newList, "3").stream().filter(u -> !oldRefs.contains(u)).toList());
        });
    }

    /* =============================================================== 읽기 */

    public SignDocVO selectSignDocOne(String docno) {
        return signMapper.selectSignDocOne(docno);
    }

    /**
     * 삭제된 문서: 관리자용.
     */
    public SignDocVO selectSignDocDeleted(String docno) {
        return signMapper.selectSignDocDeleted(docno);
    }

    /**
     * 기안자가 아니어도 볼 수 있는 문서인지 확인: 결재자, 대결자, 참조자, 수신 부서 등.
     */
    public boolean isRelated(String docno, String userno) {
        Integer cnt = signMapper.selectSignDocAuth(makeParam(docno, userno));
        return cnt > 0;
    }

    private SignVO makeParam(String docno, String userno) {
        SignVO param = new SignVO();
        param.setDocno(docno);
        param.setUserno(userno);
        return param;
    }

    private boolean isProgress(SignDocVO doc) {
        return "1".equals(doc.getDocstatus()) || "2".equals(doc.getDocstatus());
    }

    /**
     * 읽음 처리: 알림, 참조/공람의 열람일시.
     */
    public void updateRead(String docno, String userno) {
        SignVO param = makeParam(docno, userno);
        signMapper.updateSignRefRead(param);
        if (signMapper.updateSignAlertRead(param) > 0) {
            etcSvc.clearAlertCount(userno);
        }
    }

    /**
     * 문서의 버전. 상신할 때마다 바뀐다.
     */
    public String selectSignVersion(String param) {
        return signMapper.selectSignVersion(param);
    }

    /**
     * 현재 결재자가 비활성/삭제된 계정이라 결재가 멈춘 문서인지 확인.
     */
    public boolean isSignerBlocked(String param) {
        Integer cnt = signMapper.selectSignerBlocked(param);
        return cnt > 0;
    }

    /**
     * 사용자가 지금 결재(대결 포함)할 차례. 아니면 null
     */
    public SignVO selectSignTurn(String docno, String userno) {
        return signMapper.selectSignTurn(makeParam(docno, userno));
    }

    /**
     * 결재 경로.
     */
    public List<SignVO> selectSign(String param) {
        return signMapper.selectSign(param);
    }
    
    /**
     * 참조자, 공람자.
     */
    public List<SignVO> selectSignRef(String param) {
        return signMapper.selectSignRef(param);
    }

    /**
     * 수신 부서.
     */
    public List<SignReceiveVO> selectSignReceive(String param) {
        return signMapper.selectSignReceive(param);
    }

    /**
     * 첨부파일.
     */
    public List<FileVO> selectSignFileList(String param) {
        return signMapper.selectSignFileList(param);
    }

    /**
     * 마지막 결재 경로. 같은 양식을 우선한다.
     */
    public String selectSignPathLast(SignDocVO param) {
        return signMapper.selectSignPathLast(param);
    }
    
    /**
     * 처리 이력.
     */
    public List<?> selectSignHistory(String param) {
        return signMapper.selectSignHistory(param);
    }

    /* =============================================================== 처리 */

    /**
     * 결재. 결과(ssresult)는 1:승인, 2:반려, 3:전결, H:보류(차례는 그대로 두고 의견만 남긴다).
     * 현재 순서의 결재자(대결자)가 아니거나 읽은 뒤에 문서가 바뀌었으면 false.
     */
    public boolean updateSign(SignVO param) {
        String action = param.getSsresult();
        if (action == null || !action.matches("[123H]")) {
            return false;
        }
        if ("2".equals(action) || "H".equals(action)) {
            checkComment(param.getSscomment(), "2".equals(action) ? "반려 사유를 입력해 주세요." : "보류 사유를 입력해 주세요.");
        } else if (param.getSscomment() != null && param.getSscomment().length() > MAX_COMMENT) {
            throw new IllegalArgumentException("의견은 " + MAX_COMMENT + "자까지 입력할 수 있습니다.");
        }

        Boolean ret = tx.execute(status -> {
            String docno = param.getDocno();
            String userno = param.getUserno();
            SignDocVO doc = lock(docno) ? selectSignDocOne(docno) : null;
            SignVO turn = doc == null ? null : selectSignTurn(docno, userno);
            if (turn == null || !selectSignVersion(docno).equals(param.getDocver()) || ("3".equals(action) && !"Y".equals(turn.getArbitrary()))) {
                return false;
            }
            String suffix = userno.equals(turn.getUserno()) ? "" : "(대결)";
            signMapper.updateSignAlertRead(param);
            clearAlertAfterCommit(List.of(userno));

            if ("H".equals(action)) {
                insertHistory(docno, userno, "보류" + suffix, param.getSscomment());
                alert(docno, "보류", userno, List.of(doc.getUserno()));
                return true;
            }

            param.setSsno(turn.getSsno());
            signMapper.updateSign(param);
            insertHistory(docno, userno, ("1".equals(action) ? "승인" : "2".equals(action) ? "반려" : "전결") + suffix, param.getSscomment());

            if ("2".equals(action)) {	// 반려 - 결재 종료
                doc.setDocstatus("3");
                signMapper.updateSignDocStatus(doc);
                signMapper.deleteSignAlertRequest(docno);
                alert(docno, "반려", userno, List.of(doc.getUserno()));
                return true;
            }
            if ("3".equals(action)) {
                signMapper.updateSignSkip(docno);
            }
            String next = signMapper.selectSignNextStep(docno);
            if (next == null) {
                finishDoc(doc, userno);
            } else {
                boolean moved = !next.equals(doc.getDocstep());     // 병렬합의가 남아 있으면 그대로
                doc.setDocstatus("2");
                doc.setDocstep(next);
                signMapper.updateSignDocStatus(doc);
                if (moved) {
                    startStep(docno, userno);
                }
            }
            return true;
        });
        return Boolean.TRUE.equals(ret);
    }

    /**
     * 새 결재 단계 시작: 받은 시각을 기록하고 결재자에게 알린다.
     */
    private void startStep(String docno, String userno) {
        signMapper.deleteSignAlertRequest(docno);
        signMapper.updateSignReceive(docno);
        alertWaiters(docno, userno);
    }

    /**
     * 결재 완료: 문서번호 부여, 휴가 일정 등록, 수신 부서와 공람자에게 공개.
     */
    private void finishDoc(SignDocVO doc, String userno) {
        String docno = doc.getDocno();
        String key = signMapper.selectSignNumberKey(docno);
        signMapper.insertSignNumber(key);
        Integer number = signMapper.selectSignNumber(key);
        doc.setDocnum(key + "-" + String.format("%04d", number));
        if (toDate(doc.getStartdate()) != null && toDate(doc.getEnddate()) != null) {
            doc.setSsno(insertVacation(doc));
            attendSvc.insertUse(doc.getUserno(), docno, toDate(doc.getStartdate()), toDate(doc.getEnddate()), leaveType(doc));
        }
        doc.setDocstatus("4");
        signMapper.updateSignDocStatus(doc);
        signMapper.updateSignReceiveOpen(docno);
        signMapper.deleteSignAlertRequest(docno);

        alert(docno, "완료", userno, List.of(doc.getUserno()));
        alert(docno, "공람", userno, refUsers(selectSignRef(docno), "5"));
        List<String> receivers = signMapper.selectSignReceiver(docno);
        alert(docno, "수신", userno, receivers);
    }

    /**
     * 휴가 종류. 양식에서 ID가 leavetype이거나 이름이 '휴가 종류', '휴가 구분'인 선택 항목의 값. 없으면 null
     */
    private String leaveType(SignDocVO doc) {
        for (SignFieldVO field : SignFields.parse(doc.getDocfields())) {
            if (field.getType().matches("select|radio") && ("leavetype".equals(field.getId()) || field.getLabel().replace(" ", "").matches("휴가(종류|구분)"))) {
                Object value = SignFields.readValues(doc.getDocvalues()).get(field.getId());
                return value == null || value.toString().isEmpty() ? null : value.toString();
            }
        }
        return null;
    }

    /**
     * 휴가를 부서 일정으로 등록. 제목과 사유는 공개하지 않는다.
     */
    private String insertVacation(SignDocVO doc) {
        ScheduleVO sch = new ScheduleVO();
        sch.setUserno(doc.getUserno());
        String type = leaveType(doc);
        sch.setSstitle((type != null && type.contains("반차") ? type : "휴가") + ": " + doc.getUsernm());
        sch.setSstype("6");
        sch.setSsstartdate(doc.getStartdate());
        sch.setSsenddate(doc.getEnddate());
        sch.setSsstarthour("00");
        sch.setSsstartminute("00");
        sch.setSsendhour("24");
        sch.setSsendminute("00");
        sch.setSsallday("Y");
        sch.setSsrepeattype("1");
        sch.setSsisopen("D");
        sch.setSscontents("전자결재로 등록된 휴가입니다.");
        scheduleSvc.insertSchedule(sch);
        return sch.getSsno();
    }

    /**
     * 회수(기안 취소). 결재가 시작되었으면 false. 단, 현재 결재자가 비활성/삭제된 계정이면 회수할 수 있다.
     */
    public boolean updateSignDocCancel(SignDocVO param) {
        Boolean ret = tx.execute(status -> {
            if (!lock(param.getDocno()) || signMapper.updateSignDocCancel(param) == 0) {
                return false;
            }
            signMapper.updateSignReset(param.getDocno());
            signMapper.deleteSignAlertUnread(param.getDocno());
            insertHistory(param.getDocno(), param.getUserno(), "취소", null);
            return true;
        });
        return Boolean.TRUE.equals(ret);
    }

    /**
     * 삭제. 기안자는 결재가 시작되기 전에만, 관리자는 사유를 남기고 언제나 삭제할 수 있다. 삭제된 문서와 이력은 관리자가 조회할 수 있다.
     */
    public boolean deleteSignDoc(String docno, String userno, boolean admin, String comment) {
        Boolean ret = tx.execute(status -> {
            SignDocVO doc = lock(docno) ? selectSignDocOne(docno) : null;
            if (doc == null) {
                return false;
            }
            boolean mine = userno.equals(doc.getUserno()) && doc.getDocstatus().matches("[01]");
            if (!mine) {
                if (!admin) {
                    return false;
                }
                checkComment(comment, "삭제 사유를 입력해 주세요.");
            }
            signMapper.deleteSignDoc(docno);
            attendSvc.deleteUse(docno);
            if (doc.getSsno() != null) {
                ScheduleVO sch = new ScheduleVO();
                sch.setSsno(doc.getSsno());
                scheduleSvc.deleteSchedule(sch);
            }
            insertHistory(docno, userno, "삭제", mine ? null : comment);
            return true;
        });
        return Boolean.TRUE.equals(ret);
    }

    /**
     * 의견. 결재 결과와 관계없이 기안자와 결재자가 주고받는다.
     */
    public void insertSignComment(String docno, String userno, String comment) {
        checkComment(comment, "의견을 입력해 주세요.");
        tx.executeWithoutResult(status -> {
            SignDocVO doc = lock(docno) ? selectSignDocOne(docno) : null;
            if (doc == null || "0".equals(doc.getDocstatus())) {
                throw new IllegalArgumentException("의견을 등록할 수 없는 문서입니다.");
            }
            insertHistory(docno, userno, "의견", comment);
            Set<String> users = new LinkedHashSet<String>();
            users.add(doc.getUserno());
            for (SignVO sign : selectSign(docno)) {
                if (sign.getSsresult().matches("[123]")) {
                    users.add(sign.getUserno());
                }
            }
            List<String> waiters = signMapper.selectSignWaiter(docno);
            users.addAll(waiters);
            alert(docno, "의견", userno, users);
        });
    }

    /**
     * 수신 문서 처리(2:접수, 3:처리 완료, 4:반송). 자기 부서의 문서가 아니거나 순서가 맞지 않으면 false
     */
    public boolean updateSignReceive(SignReceiveVO param) {
        if (param.getRcstatus() == null || !param.getRcstatus().matches("[234]")) {
            return false;
        }
        if ("4".equals(param.getRcstatus())) {
            checkComment(param.getRccomment(), "반송 사유를 입력해 주세요.");
        } else if (param.getRccomment() != null && param.getRccomment().length() > MAX_COMMENT) {
            throw new IllegalArgumentException("의견은 " + MAX_COMMENT + "자까지 입력할 수 있습니다.");
        }
        String action = "2".equals(param.getRcstatus()) ? "접수" : "3".equals(param.getRcstatus()) ? "처리 완료" : "반송";
        Boolean ret = tx.execute(status -> {
            if (!lock(param.getDocno()) || signMapper.updateSignReceiveStatus(param) == 0) {
                return false;
            }
            insertHistory(param.getDocno(), param.getUserno(), action, param.getRccomment());
            alert(param.getDocno(), action, param.getUserno(), List.of(selectSignDocOne(param.getDocno()).getUserno()));
            return true;
        });
        return Boolean.TRUE.equals(ret);
    }

    private void checkComment(String comment, String msg) {
        if (comment == null || "".equals(comment.trim())) {
            throw new IllegalArgumentException(msg);
        }
        if (comment.length() > MAX_COMMENT) {
            throw new IllegalArgumentException("의견은 " + MAX_COMMENT + "자까지 입력할 수 있습니다.");
        }
    }

    private void insertHistory(String docno, String userno, String action, String comment) {
        SignHistoryVO param = new SignHistoryVO();
        param.setDocno(docno);
        param.setUserno(userno);
        param.setShaction(action);
        param.setShcomment(comment);
        signMapper.insertSignHistory(param);
    }

    /* =============================================================== 알림 */

    private void alertWaiters(String docno, String fromno) {
        List<String> waiters = signMapper.selectSignWaiter(docno);
        alert(docno, "결재 요청", fromno, waiters);
    }

    /**
     * 알림 등록. 본인에게는 보내지 않는다.
     */
    private void alert(String docno, String sltype, String fromno, Collection<String> usernos) {
        Set<String> users = new LinkedHashSet<String>(usernos);
        users.remove(fromno);
        for (String userno : users) {
            SignAlertVO param = new SignAlertVO();
            param.setUserno(userno);
            param.setDocno(docno);
            param.setSltype(sltype);
            param.setFromno(fromno);
            signMapper.insertSignAlert(param);
        }
        clearAlertAfterCommit(users);
        SignDocVO doc = users.isEmpty() ? null : selectSignDocOne(docno);
        if (doc != null) {
            alertSvc.push(users, "결재", "[" + sltype + "] " + doc.getDoctitle(), "signDocRead?docno=" + docno);
        }
    }

    /**
     * 커밋하기 전에 비우면 다른 요청이 이전 건수를 다시 보관할 수 있다.
     */
    private void clearAlertAfterCommit(Collection<String> usernos) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                usernos.forEach(etcSvc::clearAlertCount);
            }
        });
    }

    /**
     * 결재가 지연된 문서의 결재자(대결자 포함)에게 다시 알린다. 처리할 때까지 DELAY_DAYS일마다 반복하고, 쉬는 날에는 보내지 않는다.
     */
    @Scheduled(cron = "40 */10 9-17 * * MON-FRI")
    public void alertDelay() {
        if (scheduleSvc.getDayOff(LocalDate.now()) != null) {
            return;
        }
        for (String docno : signMapper.selectSignDelayList(new Field3VO(Integer.toString(DELAY_DAYS), null, null))) {
            try {
                remind(docno, null, "결재 지연", DELAY_DAYS * 24, true);
            } catch (RuntimeException ex) {     // 한 문서의 오류로 나머지를 알리지 못하면 안 된다
                LOGGER.error("alertDelay {}", docno, ex);
            }
        }
    }

    /**
     * 기안자가 결재자에게 다시 알린다. REMIND_HOURS 안에 이미 알렸으면(지연 알림 포함) false
     */
    public boolean updateSignRemind(String docno, String userno) {
        return remind(docno, userno, "결재 재촉", REMIND_HOURS, false);
    }

    /**
     * userno: 재촉한 기안자. 지연 알림이면 null. 읽지 않은 이전 요청은 지우고 새로 알린다.
     */
    private boolean remind(String docno, String userno, String sltype, int hours, boolean fromReceive) {
        return Boolean.TRUE.equals(tx.execute(status -> {
            SignDocVO doc = lock(docno) ? selectSignDocOne(docno) : null;
            if (doc == null || !isProgress(doc) || (userno != null && !userno.equals(doc.getUserno()))) {
                return false;
            }
            if (signMapper.updateSignRemind(new Field3VO(docno, Integer.toString(hours), fromReceive ? "Y" : "N")) == 0) {
                return false;
            }
            if (userno != null) {
                insertHistory(docno, userno, "재촉", null);
            }
            signMapper.deleteSignAlertRequest(docno);
            alert(docno, sltype, doc.getUserno(), signMapper.selectSignWaiter(docno));
            return true;
        }));
    }

    /* =============================================================== 부재/대결 */

    public List<?> selectAbsenceList(String param) {
        return signMapper.selectAbsenceList(param);
    }

    /**
     * 내가 대결자로 지정된 기간.
     */
    public List<?> selectDeputyList(String param) {
        return signMapper.selectDeputyList(param);
    }

    public void insertAbsence(SignAbsenceVO param) {
        LocalDate start = toDate(param.getStartdate());
        LocalDate end = toDate(param.getEnddate());
        if (start == null || end == null || start.isAfter(end) || end.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("부재 기간을 확인해 주세요.");
        }
        if (param.getReason() != null && param.getReason().length() > 100) {
            throw new IllegalArgumentException("사유는 100자까지 입력할 수 있습니다.");
        }
        String deputy = param.getDeputyno();
        if (deputy == null || !deputy.matches("\\d{1,9}") || deputy.equals(param.getUserno())
                || signMapper.selectSignUser(List.of(deputy)).isEmpty()) {
            throw new IllegalArgumentException("대결자를 지정해 주세요.");
        }
        Integer cnt = signMapper.selectAbsenceOverlap(param);
        if (cnt > 0) {
            throw new IllegalArgumentException("이미 등록한 부재 기간과 겹칩니다.");
        }
        signMapper.insertAbsence(param);
    }

    public void deleteAbsence(SignAbsenceVO param) {
        signMapper.deleteAbsence(param);
    }

    /* =============================================================== 등록된 결재선 */

    /**
     * 등록된 결재선. 결재할 수 없는 사람은 빼고 removed로 알린다.
     */
    public List<SignPathVO> selectSignPathList(String param) {
        List<SignPathVO> list = signMapper.selectSignPathList(param);
        // 결재선마다 조회하지 않도록 모든 결재선의 사용자를 한 번에 조회한다.
        Set<String> nos = new LinkedHashSet<String>();
        nos.add(param);
        for (SignPathVO path : list) {
            for (String user : (path.getSpsignpath() == null ? "" : path.getSpsignpath()).split("\\|\\|")) {
                String no = user.split(",", 2)[0];
                if (no.matches("\\d{1,9}")) {
                    nos.add(no);
                }
            }
        }
        Map<String, SignVO> users = list.isEmpty() ? Map.of() : selectSignUsers(new ArrayList<String>(nos));
        for (SignPathVO path : list) {
            List<String> removed = new ArrayList<String>();
            // 사용자 객체를 결재선끼리 함께 쓰므로(종류가 바뀐다) 바로 문자열로 만든다.
            path.setSpsignpath(makeSignPath(parseSignPath(path.getSpsignpath(), param, removed, n -> users)));
            path.setRemoved(String.join(", ", removed));
        }
        return list;
    }

    /**
     * 번호가 있으면 수정, 없으면 등록.
     */
    public void saveSignPath(SignPathVO param) {
        param.setSpsignpath(makeSignPath(parseSignPath(param.getSpsignpath(), param.getUserno(), null)));
        if (param.getSpno() == null || "".equals(param.getSpno())) {
            signMapper.insertSignPath(param);
        } else if (signMapper.updateSignPath(param) == 0) {
            throw new IllegalArgumentException("수정할 결재선이 없습니다. 창을 다시 열어 주세요.");
        }
    }

    public void deleteSignPath(SignPathVO param) {
        signMapper.deleteSignPath(param);
    }
}
