package gu.project;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import gu.common.CommonUtil;
import gu.common.Field3VO;
import gu.common.FileVO;
import gu.common.SearchVO;
import gu.common.UserError;
import gu.etc.AlertSvc;
import gu.member.MemberSvc;
import gu.member.UserVO;
import tools.jackson.core.JacksonException;

@Service
public class ProjectSvc {
    static final int MAX_MEMBER = 20;
    static final int MAX_REPLY = 1000;
    static final int MAX_LINK = 20;             // 업무 하나의 선행 업무
    static final int MAX_TEMPLATE_TASK = 500;
    static final BigDecimal MAX_PLAN = new BigDecimal("9999");
    static final BigDecimal MAX_DAY = new BigDecimal("24");
    static final Map<String, String> STATUS = Map.of("1", "할 일", "2", "진행 중", "3", "검토", "4", "완료");
    static final Map<String, String> PRIORITY = Map.of("1", "낮음", "2", "보통", "3", "높음");

    private final ProjectMapper projectMapper;
    private final MemberSvc memberSvc;
    private final AlertSvc alertSvc;

    public ProjectSvc(ProjectMapper projectMapper, MemberSvc memberSvc, AlertSvc alertSvc) {
        this.projectMapper = projectMapper;
        this.memberSvc = memberSvc;
        this.alertSvc = alertSvc;
    }

    public Integer selectProjectCount(SearchVO param) {
        return projectMapper.selectProjectCount(param);
    }

    public List<?> selectProjectList(SearchVO param) {
        return projectMapper.selectProjectList(param);
    }

    public ProjectVO selectProjectOne(String prno) {
        return projectMapper.selectProjectOne(prno);
    }

    public List<UserVO> selectProjectMember(String prno) {
        return projectMapper.selectProjectMember(prno);
    }

    public boolean isMember(String prno, String userno) {
        Integer cnt = projectMapper.selectProjectMemberCount(new Field3VO(prno, userno, null));
        return cnt > 0;
    }

    /**
     * 프로젝트 저장. 등록자는 항상 참여자에 포함된다.
     * 사용자가 고칠 수 있는 오류는 IllegalArgumentException으로 알린다.
     */
    @Transactional
    public void insertProject(ProjectVO param) {
        param.setPrtitle(checkTitle(param.getPrtitle(), "프로젝트명"));
        if (param.getPrstatus() == null || !param.getPrstatus().matches("[1-4]")) {
            param.setPrstatus("1");
        }
        param.setStartdate(checkDate(param.getStartdate()));
        param.setEnddate(checkDate(param.getEnddate()));
        if (param.getStartdate() != null && param.getEnddate() != null && param.getStartdate().compareTo(param.getEnddate()) > 0) {
            throw new IllegalArgumentException("종료일이 시작일보다 빠릅니다.");
        }

        Set<String> members = new LinkedHashSet<String>();
        members.add(param.getUserno());
        members.addAll(memberSvc.selectActiveUsernos(param.getMembers()));
        if (members.size() > MAX_MEMBER) {
            throw new IllegalArgumentException("참여 인원은 " + MAX_MEMBER + "명까지 지정할 수 있습니다.");
        }

        TemplateData template = null;
        if (param.getPrno() == null || "".equals(param.getPrno())) {
            param.setPrno(null);
            template = readTemplate(param);
            projectMapper.insertProject(param);
        } else {
            projectMapper.updateProject(param);
            projectMapper.deleteProjectMember(param.getPrno());
        }
        for (String member : members) {
            projectMapper.insertProjectMember(new Field3VO(param.getPrno(), member, null));
        }
        projectMapper.updateTaskManagerClear(param.getPrno());
        if (template != null) {
            insertTemplateRows(param, template);
        }
    }

    public void deleteProject(String prno) {
        projectMapper.deleteProject(prno);
    }

    public List<TaskVO> selectTaskList(String prno) {
        return projectMapper.selectTaskList(prno);
    }

    public TaskVO selectTaskOne(String ptno) {
        return projectMapper.selectTaskOne(ptno);
    }

    @Transactional
    public void insertTask(TaskVO param) {
        param.setPttitle(checkTitle(param.getPttitle(), "업무명"));
        if (param.getPtstatus() == null || !param.getPtstatus().matches("[1-4]")) {
            param.setPtstatus("1");
        }
        if (param.getPtpriority() == null || !param.getPtpriority().matches("[1-3]")) {
            param.setPtpriority("2");
        }
        param.setStartdate(checkDate(param.getStartdate()));
        param.setDuedate(checkDate(param.getDuedate()));
        if (param.getStartdate() != null && param.getDuedate() != null && param.getStartdate().compareTo(param.getDuedate()) > 0) {
            throw new IllegalArgumentException("마감일이 시작일보다 빠릅니다.");
        }
        checkParent(param);
        checkMilestone(param);
        param.setPlanhour(checkHour(param.getPlanhour(), MAX_PLAN, "예상 시간"));
        if ("".equals(param.getManagerno())) {
            param.setManagerno(null);
        }
        if (param.getManagerno() != null && !isMember(param.getPrno(), param.getManagerno())) {
            throw new IllegalArgumentException("담당자는 프로젝트 참여자 중에서 선택해 주세요.");
        }

        projectMapper.updateProjectDate(param.getPrno());      // 프로젝트를 먼저 잠근다. 나중에 잠그면 동시에 등록할 때 교착 상태가 된다
        boolean isNew = param.getPtno() == null || "".equals(param.getPtno());
        TaskVO before = isNew ? new TaskVO() : selectTaskOne(param.getPtno());
        if (isNew) {
            param.setPtno(null);
            projectMapper.insertTask(param);
            insertLog(param.getPtno(), param.getUserno(), "업무를 등록했습니다.");
        } else {
            projectMapper.updateTask(param);
            insertChangeLog(before, selectTaskOne(param.getPtno()), param.getUserno());
        }
        if (param.getManagerno() != null && !param.getManagerno().equals(before.getManagerno())) {
            alert(List.of(param.getManagerno()), "담당 업무로 지정되었습니다: ", param, param.getUserno());
        }
        if (!isNew) {
            alertDone(before.getPtstatus(), param, before.getUserno(), param.getUserno());
        }
    }

    /**
     * 상위 업무 확인. 하위 업무는 한 단계만 만들 수 있다.
     */
    private void checkParent(TaskVO param) {
        if (param.getParentno() == null || "".equals(param.getParentno())) {
            param.setParentno(null);
            return;
        }
        TaskVO parent = selectTaskOne(param.getParentno());
        if (parent == null || !parent.getPrno().equals(param.getPrno()) || parent.getPtno().equals(param.getPtno())) {
            throw new IllegalArgumentException("상위 업무를 확인해 주세요.");
        }
        if (parent.getParentno() != null || (param.getPtno() != null && !"".equals(param.getPtno()) && !selectSubTaskList(param.getPtno()).isEmpty())) {
            throw new IllegalArgumentException("하위 업무는 한 단계만 만들 수 있습니다.");
        }
        if (selectLinks(param.getPrno()).getOrDefault(param.getPtno(), Set.of()).contains(parent.getPtno())
                || selectLinks(param.getPrno()).getOrDefault(parent.getPtno(), Set.of()).contains(param.getPtno())) {
            throw new IllegalArgumentException("선행 업무로 연결한 업무는 상위 업무로 지정할 수 없습니다.");
        }
    }

    /**
     * userno: 단계를 바꾼 사람
     */
    @Transactional
    public void updateTaskStatus(TaskVO param, String userno) {
        TaskVO before = selectTaskOne(param.getPtno());
        projectMapper.updateTaskStatus(param);
        projectMapper.updateProjectDate(param.getPrno());
        insertChangeLog(before, selectTaskOne(param.getPtno()), userno);
        alertDone(before.getPtstatus(), param, before.getUserno(), userno);
    }

    @Transactional
    public void deleteTask(TaskVO param) {
        projectMapper.deleteTask(param.getPtno());
        projectMapper.updateTaskParentClear(param.getPtno());
        projectMapper.deleteTaskLinkAll(param.getPtno());
        projectMapper.updateProjectDate(param.getPrno());
    }

    /* =============================================================== 변경 이력, 댓글, 첨부 */

    private void insertChangeLog(TaskVO before, TaskVO after, String userno) {
        List<String> logs = new ArrayList<String>();
        addLog(logs, "업무명", before.getPttitle(), after.getPttitle());
        addLog(logs, "단계", STATUS.get(before.getPtstatus()), STATUS.get(after.getPtstatus()));
        addLog(logs, "담당자", before.getManagernm(), after.getManagernm());
        addLog(logs, "우선순위", PRIORITY.get(before.getPtpriority()), PRIORITY.get(after.getPtpriority()));
        addLog(logs, "시작일", before.getStartdate(), after.getStartdate());
        addLog(logs, "마감일", before.getDuedate(), after.getDuedate());
        addLog(logs, "상위 업무", before.getParenttitle(), after.getParenttitle());
        addLog(logs, "마일스톤", before.getPmtitle(), after.getPmtitle());
        addLog(logs, "예상 시간", before.getPlanhour(), after.getPlanhour());
        if (!text(before.getPtcontents()).equals(text(after.getPtcontents()))) {
            logs.add("설명을 수정했습니다.");
        }
        if (!logs.isEmpty()) {
            insertLog(after.getPtno(), userno, String.join("\n", logs));
        }
    }

    private static String text(String str) {
        return str == null ? "" : str.replace("\r", "").trim();
    }

    private static void addLog(List<String> logs, String name, String before, String after) {
        if (!text(before).equals(text(after))) {
            logs.add(name + ": " + ("".equals(text(before)) ? "없음" : before) + " → " + ("".equals(text(after)) ? "없음" : after));
        }
    }

    private void insertLog(String ptno, String userno, String contents) {
        TaskReplyVO param = new TaskReplyVO();
        param.setPtno(ptno);
        param.setUserno(userno);
        param.setTrtype("L");
        param.setTrcontents(contents.length() > MAX_REPLY ? contents.substring(0, MAX_REPLY) : contents);
        projectMapper.insertTaskReply(param);
    }

    public List<TaskReplyVO> selectTaskReplyList(String ptno) {
        return projectMapper.selectTaskReplyList(ptno);
    }

    public List<TaskVO> selectSubTaskList(String ptno) {
        return projectMapper.selectSubTaskList(ptno);
    }

    /**
     * 댓글. 담당자, 등록자와 먼저 댓글을 쓴 참여자에게 알린다.
     */
    @Transactional
    public void insertTaskReply(TaskVO task, String userno, String usernm, String contents) {
        if (contents == null || contents.isBlank() || contents.length() > MAX_REPLY) {
            throw new UserError("댓글을 " + MAX_REPLY + "자 이내로 입력해 주세요.");
        }
        Set<String> users = new LinkedHashSet<String>();
        users.add(task.getUserno());
        if (task.getManagerno() != null) {
            users.add(task.getManagerno());
        }
        selectTaskReplyList(task.getPtno()).stream().filter(reply -> "R".equals(reply.getTrtype())).forEach(reply -> users.add(reply.getUserno()));
        TaskReplyVO param = new TaskReplyVO();
        param.setPtno(task.getPtno());
        param.setUserno(userno);
        param.setTrtype("R");
        param.setTrcontents(contents.trim());
        projectMapper.insertTaskReply(param);
        // 프로젝트에서 빠진 사람에게는 알리지 않는다
        Set<String> members = selectProjectMember(task.getPrno()).stream().map(UserVO::getUserno).collect(Collectors.toSet());
        alert(users.stream().filter(members::contains).toList(), usernm + "님의 댓글: ", task, userno);
    }

    /**
     * 본인이 쓴 댓글만 삭제된다.
     */
    public void deleteTaskReply(String trno, String userno) {
        TaskReplyVO param = new TaskReplyVO();
        param.setTrno(trno);
        param.setUserno(userno);
        projectMapper.deleteTaskReply(param);
    }

    public List<FileVO> selectTaskFileList(String ptno) {
        return projectMapper.selectTaskFileList(ptno);
    }

    public void insertTaskFile(String ptno, String userno, List<FileVO> files) {
        for (FileVO file : files) {
            projectMapper.insertTaskFile(Map.of("ptno", ptno, "userno", userno, "file", file));
            insertLog(ptno, userno, "파일 첨부: " + file.getFilename());
        }
    }

    /**
     * field1: 업무번호, field2: 올린 사람, field3: 파일명. 없으면 null
     */
    public Field3VO selectTaskFileOwner(String fileno) {
        return projectMapper.selectTaskFileOwner(fileno);
    }

    public void deleteTaskFile(String fileno, Field3VO file, String userno) {
        projectMapper.deleteTaskFile(fileno);
        insertLog(file.getField1(), userno, "파일 삭제: " + file.getField3());
    }

    /* =============================================================== 선후행 관계 */

    /**
     * 프로젝트의 선행 업무. 업무번호 -> 먼저 끝나야 하는 업무번호
     */
    private Map<String, Set<String>> selectLinks(String prno) {
        Map<String, Set<String>> ret = new HashMap<String, Set<String>>();
        projectMapper.selectTaskLinkList(prno).forEach(link -> ret.computeIfAbsent(link.getField1(), key -> new LinkedHashSet<String>()).add(link.getField2()));
        return ret;
    }

    /**
     * 선행 업무 연결. 서로 기다리게 되는 연결은 막는다.
     */
    @Transactional
    public void insertTaskLink(TaskVO task, String prevno, String userno) {
        projectMapper.updateProjectDate(task.getPrno());       // 동시에 연결해서 순환이 생기지 않도록 프로젝트를 먼저 잠근다
        TaskVO prev = prevno == null || prevno.isEmpty() ? null : selectTaskOne(prevno);
        if (prev == null || !prev.getPrno().equals(task.getPrno()) || prev.getPtno().equals(task.getPtno())) {
            throw new UserError("선행 업무를 선택해 주세요.");
        }
        if (prev.getPtno().equals(task.getParentno()) || task.getPtno().equals(prev.getParentno())) {
            throw new UserError("상위 업무와 하위 업무는 선행 업무로 연결할 수 없습니다.");
        }
        Map<String, Set<String>> links = selectLinks(task.getPrno());
        if (isReachable(links, prev.getPtno(), task.getPtno())) {
            throw new UserError("서로 기다리게 되므로 연결할 수 없습니다.");
        }
        if (links.getOrDefault(task.getPtno(), Set.of()).size() >= MAX_LINK) {
            throw new UserError("선행 업무는 " + MAX_LINK + "개까지 연결할 수 있습니다.");
        }
        if (projectMapper.insertTaskLink(new Field3VO(task.getPtno(), prev.getPtno(), null)) > 0) {
            insertLog(task.getPtno(), userno, "선행 업무 추가: " + prev.getPttitle());
        }
    }

    /**
     * from에서 선행 업무를 따라가면 to가 나오는지 여부
     */
    static boolean isReachable(Map<String, Set<String>> links, String from, String to) {
        Set<String> visited = new HashSet<String>();
        Deque<String> queue = new ArrayDeque<String>(List.of(from));
        while (!queue.isEmpty()) {
            String no = queue.poll();
            if (no.equals(to)) {
                return true;
            }
            if (visited.add(no)) {
                queue.addAll(links.getOrDefault(no, Set.of()));
            }
        }
        return false;
    }

    @Transactional
    public void deleteTaskLink(TaskVO task, String prevno, String userno) {
        TaskVO prev = selectTaskOne(prevno);
        if (projectMapper.deleteTaskLink(new Field3VO(task.getPtno(), prevno, null)) > 0 && prev != null) {
            insertLog(task.getPtno(), userno, "선행 업무 삭제: " + prev.getPttitle());
        }
    }

    /* =============================================================== 마일스톤 */

    public List<MilestoneVO> selectMilestoneList(String prno) {
        return projectMapper.selectMilestoneList(prno);
    }

    public MilestoneVO selectMilestoneOne(String pmno) {
        return projectMapper.selectMilestoneOne(pmno);
    }

    private void checkMilestone(TaskVO param) {
        if (param.getPmno() == null || "".equals(param.getPmno())) {
            param.setPmno(null);
            return;
        }
        MilestoneVO milestone = selectMilestoneOne(param.getPmno());
        if (milestone == null || !milestone.getPrno().equals(param.getPrno())) {
            throw new IllegalArgumentException("마일스톤을 확인해 주세요.");
        }
    }

    public void saveMilestone(MilestoneVO param) {
        param.setPmtitle(checkTitle(param.getPmtitle(), "마일스톤"));
        param.setPmdate(checkDate(param.getPmdate()));
        if (param.getPmdate() == null) {
            throw new UserError("목표일을 입력해 주세요.");
        }
        param.setPmdone("Y".equals(param.getPmdone()) ? "Y" : "N");
        if (param.getPmno() == null || "".equals(param.getPmno())) {
            param.setPmno(null);
            projectMapper.insertMilestone(param);
        } else {
            projectMapper.updateMilestone(param);
        }
    }

    /**
     * 삭제. 업무는 남고 마일스톤만 비운다.
     */
    @Transactional
    public void deleteMilestone(String pmno) {
        projectMapper.updateTaskMilestoneClear(pmno);
        projectMapper.deleteMilestone(pmno);
    }

    /* =============================================================== 투입 시간 */

    public List<TaskTimeVO> selectTaskTimeList(String ptno) {
        return projectMapper.selectTaskTimeList(ptno);
    }

    public List<TaskTimeVO> selectProjectTimeList(String prno) {
        return projectMapper.selectProjectTimeList(prno);
    }

    public void insertTaskTime(TaskTimeVO param) {
        param.setTtdate(checkDate(param.getTtdate()));
        if (param.getTtdate() == null || param.getTtdate().compareTo(LocalDate.now().toString()) > 0) {
            throw new UserError("일한 날짜를 확인해 주세요. 오늘까지 등록할 수 있습니다.");
        }
        param.setTthour(checkHour(param.getTthour(), MAX_DAY, "투입 시간"));
        if (param.getTthour() == null) {
            throw new UserError("투입 시간을 입력해 주세요.");
        }
        if (projectMapper.selectDayHour(param).add(new BigDecimal(param.getTthour())).compareTo(MAX_DAY) > 0) {
            throw new UserError("하루에 등록한 시간이 24시간을 넘습니다.");
        }
        if (param.getTtmemo() != null && param.getTtmemo().length() > 200) {
            throw new UserError("메모는 200자까지 입력할 수 있습니다.");
        }
        projectMapper.insertTaskTime(param);
    }

    /**
     * 본인이 등록한 시간만 삭제된다.
     */
    public void deleteTaskTime(String ttno, String userno) {
        projectMapper.deleteTaskTime(new Field3VO(ttno, userno, null));
    }

    /**
     * 시간의 합. 0.1을 더할 때 생기는 오차가 없도록 BigDecimal로 더한다.
     */
    static String sumHours(Stream<String> hours) {
        return hours.filter(hour -> hour != null).map(BigDecimal::new).reduce(BigDecimal.ZERO, BigDecimal::add).stripTrailingZeros().toPlainString();
    }

    /**
     * 0.25시간 단위의 시간. 비어 있으면 null
     */
    static String checkHour(String hour, BigDecimal max, String name) {
        if (hour == null || hour.isBlank()) {
            return null;
        }
        if (!hour.trim().matches("\\d{1,4}(\\.\\d{1,2})?")) {
            throw new UserError(name + "을(를) 확인해 주세요.");
        }
        BigDecimal ret = new BigDecimal(hour.trim());
        if (ret.signum() <= 0 || ret.compareTo(max) > 0 || ret.multiply(new BigDecimal("4")).stripTrailingZeros().scale() > 0) {
            throw new UserError(name + "은(는) 0.25시간 단위로 " + max + "시간까지 입력할 수 있습니다.");
        }
        return ret.stripTrailingZeros().toPlainString();
    }

    /* =============================================================== 템플릿 */

    public List<TemplateVO> selectTemplateList(String userno) {
        return projectMapper.selectTemplateList(userno);
    }

    /**
     * 사용할 수 있는 템플릿. 없으면 null
     */
    public TemplateVO selectTemplateOne(String plno, String userno) {
        return projectMapper.selectTemplateOne(new Field3VO(plno, userno, null));
    }

    public void deleteTemplate(String plno) {
        projectMapper.deleteTemplate(plno);
    }

    /**
     * 프로젝트의 업무와 마일스톤을 템플릿으로 저장한다. 담당자, 단계, 댓글, 첨부, 투입 시간은 저장하지 않는다.
     */
    public void insertTemplate(TemplateVO param, ProjectVO project) {
        param.setPltitle(checkTitle(param.getPltitle(), "템플릿 이름"));
        param.setShareyn("Y".equals(param.getShareyn()) ? "Y" : "N");
        TemplateData data = makeTemplate(project, selectTaskList(project.getPrno()), selectMilestoneList(project.getPrno()));
        if (data.tasks().isEmpty() && data.milestones().isEmpty()) {
            throw new UserError("템플릿으로 저장할 업무가 없습니다.");
        }
        if (data.tasks().size() > MAX_TEMPLATE_TASK) {
            throw new UserError("업무가 " + MAX_TEMPLATE_TASK + "개를 넘는 프로젝트는 템플릿으로 저장할 수 없습니다.");
        }
        param.setTaskcnt(data.tasks().size());
        param.setPldata(CommonUtil.MAPPER.writeValueAsString(data));
        projectMapper.insertTemplate(param);
    }

    /**
     * 기준일은 프로젝트 시작일. 없으면 업무와 마일스톤의 가장 빠른 날짜
     */
    static TemplateData makeTemplate(ProjectVO project, List<TaskVO> list, List<MilestoneVO> milestones) {
        String base = project.getStartdate() != null && !project.getStartdate().isEmpty() ? project.getStartdate()
                : Stream.concat(list.stream().flatMap(t -> Stream.of(text(t.getStartdate()), text(t.getDuedate()))), milestones.stream().map(MilestoneVO::getPmdate))
                        .filter(date -> !date.isEmpty()).min(String::compareTo).orElse(null);
        // 만든 순서대로 저장하되, 상위 업무를 하위 업무보다 앞에 둔다
        List<TaskVO> tasks = new ArrayList<TaskVO>(list);
        tasks.sort((a, b) -> a.getParentno() == null ^ b.getParentno() == null ? (a.getParentno() == null ? -1 : 1)
                : Integer.compare(Integer.parseInt(a.getPtno()), Integer.parseInt(b.getPtno())));
        List<String> nos = tasks.stream().map(TaskVO::getPtno).toList();
        List<String> pmnos = milestones.stream().map(MilestoneVO::getPmno).toList();
        return new TemplateData(project.getPrcontents(), days(base, project.getEnddate()),
                milestones.stream().map(m -> new TemplateData.Milestone(m.getPmtitle(), days(base, m.getPmdate()))).toList(),
                tasks.stream().map(t -> new TemplateData.Task(t.getPttitle(), t.getPtcontents(), t.getPtpriority(), days(base, t.getStartdate()), days(base, t.getDuedate()),
                        t.getPlanhour(), index(nos, t.getParentno()), index(pmnos, t.getPmno()),
                        t.getPrevnos() == null ? List.of() : Stream.of(t.getPrevnos().split(",")).map(no -> index(nos, no)).filter(i -> i != null).toList())).toList());
    }

    private static Integer index(List<String> nos, String no) {
        int ret = no == null ? -1 : nos.indexOf(no);
        return ret < 0 ? null : ret;
    }

    private static Integer days(String base, String date) {
        return base == null || date == null || date.isEmpty() ? null : (int) ChronoUnit.DAYS.between(LocalDate.parse(base), LocalDate.parse(date));
    }

    private static String plus(LocalDate base, Integer days) {
        return days == null ? null : base.plusDays(days).toString();
    }

    /**
     * 새 프로젝트에 적용할 템플릿. 비워 둔 설명과 종료일은 템플릿의 값으로 채운다. 고르지 않았으면 null
     */
    private TemplateData readTemplate(ProjectVO param) {
        if (param.getPlno() == null || "".equals(param.getPlno())) {
            return null;
        }
        TemplateVO template = selectTemplateOne(param.getPlno(), param.getUserno());
        if (template == null) {
            throw new IllegalArgumentException("삭제되었거나 사용할 수 없는 템플릿입니다.");
        }
        TemplateData data;
        try {
            data = CommonUtil.MAPPER.readValue(template.getPldata(), TemplateData.class);
        } catch (JacksonException ex) {
            throw new IllegalArgumentException("삭제되었거나 사용할 수 없는 템플릿입니다.", ex);
        }
        if (param.getPrcontents() == null || param.getPrcontents().isBlank()) {
            param.setPrcontents(data.contents());
        }
        if (param.getStartdate() != null && param.getEnddate() == null && data.days() != null && data.days() >= 0) {
            param.setEnddate(plus(LocalDate.parse(param.getStartdate()), data.days()));
        }
        return data;
    }

    /**
     * 템플릿의 마일스톤과 업무를 만든다. 시작일이 없으면 오늘을 기준으로 한다.
     */
    private void insertTemplateRows(ProjectVO project, TemplateData data) {
        LocalDate base = project.getStartdate() == null ? LocalDate.now() : LocalDate.parse(project.getStartdate());
        List<String> pmnos = new ArrayList<String>();
        for (TemplateData.Milestone item : data.milestones()) {
            MilestoneVO milestone = new MilestoneVO();
            milestone.setPrno(project.getPrno());
            milestone.setPmtitle(item.title());
            milestone.setPmdate(plus(base, item.day()));
            milestone.setPmdone("N");
            projectMapper.insertMilestone(milestone);
            pmnos.add(milestone.getPmno());
        }
        List<String> nos = new ArrayList<String>();
        for (TemplateData.Task item : data.tasks()) {
            TaskVO task = new TaskVO();
            task.setPrno(project.getPrno());
            task.setUserno(project.getUserno());
            task.setPttitle(item.title());
            task.setPtcontents(item.contents());
            task.setPtstatus("1");
            task.setPtpriority(item.priority());
            task.setStartdate(plus(base, item.start()));
            task.setDuedate(plus(base, item.due()));
            task.setPlanhour(item.planhour());
            task.setParentno(item.parent() == null ? null : nos.get(item.parent()));
            task.setPmno(item.milestone() == null ? null : pmnos.get(item.milestone()));
            projectMapper.insertTask(task);
            insertLog(task.getPtno(), project.getUserno(), "업무를 등록했습니다.");
            nos.add(task.getPtno());
        }
        for (int i = 0; i < nos.size(); i++) {
            for (Integer prev : data.tasks().get(i).prevs()) {
                projectMapper.insertTaskLink(new Field3VO(nos.get(i), nos.get(prev), null));
            }
        }
    }

    /* =============================================================== 알림, 내 업무 */

    private void alert(List<String> users, String message, TaskVO task, String fromno) {
        alertSvc.insertAlert(users, "업무", message + task.getPttitle(), "taskRead?ptno=" + task.getPtno(), fromno);
    }

    /**
     * 완료되면 등록한 사람과, 이 업무가 끝나서 시작할 수 있게 된 후행 업무의 담당자에게 알린다.
     */
    private void alertDone(String before, TaskVO task, String owner, String userno) {
        if (!"4".equals(task.getPtstatus()) || "4".equals(before)) {
            return;
        }
        if (isMember(task.getPrno(), owner)) {
            alert(List.of(owner), "업무가 완료되었습니다: ", task, userno);
        }
        for (TaskVO next : projectMapper.selectReadyTaskList(task.getPtno())) {
            alert(List.of(next.getManagerno()), "선행 업무가 끝나서 시작할 수 있습니다: ", next, userno);
        }
    }

    /**
     * 마감일이 오늘이나 내일인 업무를 담당자에게 한 번 알린다.
     */
    @Scheduled(cron = "30 */10 8-18 * * *")
    public void alertDue() {
        for (TaskVO task : projectMapper.selectDueTaskList()) {
            if (projectMapper.updateTaskDueAlert(task) > 0) {
                alert(List.of(task.getManagerno()), (LocalDate.now().toString().equals(task.getDuedate()) ? "오늘" : "내일") + " 마감: ", task, null);
            }
        }
    }

    public Integer selectMyTaskCount(TaskSearchVO param) {
        return projectMapper.selectMyTaskCount(param);
    }

    public List<TaskVO> selectMyTaskList(TaskSearchVO param) {
        return projectMapper.selectMyTaskList(param);
    }

    private String checkTitle(String title, String name) {
        String ret = title == null ? "" : title.trim();
        if ("".equals(ret) || ret.length() > 100) {
            throw new UserError(name + "을(를) 100자 이내로 입력해 주세요.");
        }
        return ret;
    }

    private String checkDate(String date) {
        if (date == null || "".equals(date)) {
            return null;
        }
        try {
            return LocalDate.parse(date).toString();
        } catch (DateTimeParseException ex) {
            throw new UserError("날짜 형식이 올바르지 않습니다.");
        }
    }
}
