package gu.project;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import gu.common.Field3VO;
import gu.common.FileUtil;
import gu.common.SearchVO;
import gu.common.UserError;
import gu.member.UserVO;
import gu.messenger.MessengerNotifier;
import gu.messenger.MessengerSvc;

@Controller
public class ProjectCtr {

    private final ProjectSvc projectSvc;
    private final MessengerSvc messengerSvc;
    private final MessengerNotifier messengerNotifier;

    public ProjectCtr(ProjectSvc projectSvc, MessengerSvc messengerSvc, MessengerNotifier messengerNotifier) {
        this.projectSvc = projectSvc;
        this.messengerSvc = messengerSvc;
        this.messengerNotifier = messengerNotifier;
    }

    /**
     * 참여 프로젝트 리스트. 관리자는 전체를 볼 수 있다.
     */
    @GetMapping("/projectList")
    public String projectList(HttpServletRequest request, SearchVO searchVO, ModelMap modelMap) {
        String userno = getUserno(request);

        searchVO.setUserno(userno);
        if (!isAdmin(request) || !"all".equals(searchVO.getSearchExt1())) {
            searchVO.setSearchExt1("");
        }
        searchVO.pageCalculate( projectSvc.selectProjectCount(searchVO) ); // startRow, endRow

        modelMap.addAttribute("searchVO", searchVO);
        modelMap.addAttribute("listview", projectSvc.selectProjectList(searchVO));

        return "project/ProjectList";
    }

    /**
     * 쓰기.
     */
    @GetMapping("/projectForm")
    public String projectForm(HttpServletRequest request, String prno, String plno, ModelMap modelMap) {
        ProjectVO projectInfo = new ProjectVO();
        projectInfo.setPrstatus("1");
        if (prno != null) {
            projectInfo = projectSvc.selectProjectOne(prno);
            if (!canEdit(request, projectInfo)) {
                return "common/noAuth";
            }
            var members = projectSvc.selectProjectMember(prno);
            projectInfo.setMembers(members.stream().map(u -> u.getUserno()).collect(Collectors.joining(",")));
            projectInfo.setMembernms(members.stream().map(u -> u.getUsernm()).collect(Collectors.joining(",")));
        }
        if (prno == null) {
            projectInfo.setPlno(plno);
            modelMap.addAttribute("templateList", projectSvc.selectTemplateList(getUserno(request)));
        }
        modelMap.addAttribute("projectInfo", projectInfo);

        return "project/ProjectForm";
    }

    /**
     * 저장.
     */
    @PostMapping("/projectSave")
    public String projectSave(HttpServletRequest request, ProjectVO projectInfo, ModelMap modelMap) {
        projectInfo.setUserno(getUserno(request));
        if (projectInfo.getPrno() != null && !"".equals(projectInfo.getPrno())) {
            ProjectVO old = projectSvc.selectProjectOne(projectInfo.getPrno());
            if (!canEdit(request, old)) {
                return "common/noAuth";
            }
            projectInfo.setUserno(old.getUserno());    // 관리자가 수정해도 등록자는 유지
        }

        try {
            projectSvc.insertProject(projectInfo);
        } catch (IllegalArgumentException ex) {
            modelMap.addAttribute("msg", ex.getMessage());
            return "common/message";
        }
        messengerSvc.syncProject(projectInfo.getPrno()).forEach(messengerNotifier::sendMessage);
        modelMap.addAttribute("url", "projectRead?prno=" + projectInfo.getPrno());
        return "common/formClose";
    }

    /**
     * 읽기: 업무 보드.
     */
    @GetMapping("/projectRead")
    public String projectRead(HttpServletRequest request, String prno, ModelMap modelMap) {
        ProjectVO projectInfo = projectSvc.selectProjectOne(prno);
        if (projectInfo == null) {
            return "common/noAuth";
        }
        List<UserVO> memberList = projectSvc.selectProjectMember(prno);
        if (!isAdmin(request) && memberList.stream().noneMatch(u -> u.getUserno().equals(getUserno(request)))) {
            return "common/noAuth";
        }

        modelMap.addAttribute("projectInfo", projectInfo);
        modelMap.addAttribute("memberList", memberList);
        List<TaskVO> taskList = projectSvc.selectTaskList(prno);
        modelMap.addAttribute("taskList", taskList);
        modelMap.addAttribute("milestoneList", projectSvc.selectMilestoneList(prno));
        modelMap.addAttribute("timeList", projectSvc.selectProjectTimeList(prno));
        modelMap.addAttribute("planSum", ProjectSvc.sumHours(taskList.stream().map(TaskVO::getPlanhour)));
        modelMap.addAttribute("useSum", ProjectSvc.sumHours(taskList.stream().map(TaskVO::getUsehour)));
        modelMap.addAttribute("today", LocalDate.now().toString());
        modelMap.addAttribute("canEdit", canEdit(request, projectInfo));

        return "project/ProjectRead";
    }

    /**
     * 삭제.
     */
    @PostMapping("/projectDelete")
    public String projectDelete(HttpServletRequest request, String prno, ModelMap modelMap) {
        if (!canEdit(request, projectSvc.selectProjectOne(prno))) {
            return "common/noAuth";
        }
        projectSvc.deleteProject(prno);

        modelMap.addAttribute("url", "projectList");
        modelMap.addAttribute("deleted", true);
        return "common/formClose";
    }

    /**
     * 업무 저장. Ajax용.
     */
    @PostMapping("/taskSave")
    @ResponseBody
    public String taskSave(HttpServletRequest request, TaskVO taskInfo) {
        if (taskInfo.getPtno() != null && !"".equals(taskInfo.getPtno())) {
            TaskVO old = projectSvc.selectTaskOne(taskInfo.getPtno());
            taskInfo.setPrno(old == null ? null : old.getPrno());
        }
        if (!canAccess(request, taskInfo.getPrno())) {
            return "권한이 없습니다.";
        }

        taskInfo.setUserno(getUserno(request));
        try {
            projectSvc.insertTask(taskInfo);
            return "OK";
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    /**
     * 업무 단계 이동. Ajax용.
     */
    @PostMapping("/taskMove")
    @ResponseBody
    public String taskMove(HttpServletRequest request, String ptno, String ptstatus) {
        TaskVO taskInfo = projectSvc.selectTaskOne(ptno);
        if (taskInfo == null || ptstatus == null || !ptstatus.matches("[1-4]") || !canAccess(request, taskInfo.getPrno())) {
            return "권한이 없습니다.";
        }
        taskInfo.setPtstatus(ptstatus);
        projectSvc.updateTaskStatus(taskInfo, getUserno(request));
        return "OK";
    }

    /**
     * 업무 삭제. Ajax용.
     */
    @PostMapping("/taskDelete")
    @ResponseBody
    public String taskDelete(HttpServletRequest request, String ptno) {
        TaskVO taskInfo = projectSvc.selectTaskOne(ptno);
        if (taskInfo == null || !canAccess(request, taskInfo.getPrno())) {
            return "권한이 없습니다.";
        }
        projectSvc.deleteTask(taskInfo);
        return "OK";
    }

    /**
     * 업무 읽기: 상세, 하위 업무, 첨부, 댓글과 변경 이력.
     */
    @GetMapping("/taskRead")
    public String taskRead(HttpServletRequest request, String ptno, ModelMap modelMap) {
        TaskVO task = projectSvc.selectTaskOne(ptno);
        if (task == null || !canAccess(request, task.getPrno())) {
            return "common/noAuth";
        }
        modelMap.addAttribute("task", task);
        modelMap.addAttribute("memberList", projectSvc.selectProjectMember(task.getPrno()));
        modelMap.addAttribute("subList", projectSvc.selectSubTaskList(ptno));
        // 상위 업무로 고를 수 있는 업무
        List<TaskVO> taskList = projectSvc.selectTaskList(task.getPrno());
        modelMap.addAttribute("parentList", taskList.stream()
                .filter(t -> t.getParentno() == null && !t.getPtno().equals(ptno)).toList());
        List<String> prevs = taskList.stream().filter(t -> t.getPtno().equals(ptno)).flatMap(t -> split(t.getPrevnos())).toList();
        modelMap.addAttribute("prevList", taskList.stream().filter(t -> prevs.contains(t.getPtno())).toList());
        modelMap.addAttribute("nextList", taskList.stream().filter(t -> split(t.getPrevnos()).anyMatch(ptno::equals)).toList());
        // 선행 업무로 고를 수 있는 업무
        modelMap.addAttribute("linkList", taskList.stream().filter(t -> !t.getPtno().equals(ptno) && !prevs.contains(t.getPtno())
                && !t.getPtno().equals(task.getParentno()) && !ptno.equals(t.getParentno())).toList());
        modelMap.addAttribute("milestoneList", projectSvc.selectMilestoneList(task.getPrno()));
        List<TaskTimeVO> timeList = projectSvc.selectTaskTimeList(ptno);
        modelMap.addAttribute("timeList", timeList);
        modelMap.addAttribute("useSum", ProjectSvc.sumHours(timeList.stream().map(TaskTimeVO::getTthour)));
        modelMap.addAttribute("fileList", projectSvc.selectTaskFileList(ptno));
        modelMap.addAttribute("replyList", projectSvc.selectTaskReplyList(ptno));
        modelMap.addAttribute("today", LocalDate.now().toString());
        return "project/TaskRead";
    }

    private static Stream<String> split(String nos) {
        return nos == null ? Stream.empty() : Stream.of(nos.split(","));
    }

    /**
     * 선행 업무 연결과 해제. Ajax용.
     */
    @PostMapping("/taskLinkSave")
    @ResponseBody
    public String taskLinkSave(HttpServletRequest request, String ptno, String prevno) {
        projectSvc.insertTaskLink(getTask(request, ptno), prevno, getUserno(request));
        return "OK";
    }

    @PostMapping("/taskLinkDelete")
    @ResponseBody
    public String taskLinkDelete(HttpServletRequest request, String ptno, String prevno) {
        projectSvc.deleteTaskLink(getTask(request, ptno), prevno, getUserno(request));
        return "OK";
    }

    /**
     * 투입 시간. 본인의 시간만 등록하고 삭제한다. Ajax용.
     */
    @PostMapping("/taskTimeSave")
    @ResponseBody
    public String taskTimeSave(HttpServletRequest request, TaskTimeVO param) {
        getTask(request, param.getPtno());
        param.setUserno(getUserno(request));
        projectSvc.insertTaskTime(param);
        return "OK";
    }

    @PostMapping("/taskTimeDelete")
    @ResponseBody
    public String taskTimeDelete(HttpServletRequest request, String ttno) {
        projectSvc.deleteTaskTime(ttno, getUserno(request));
        return "OK";
    }

    /**
     * 마일스톤: 프로젝트 등록자와 관리자가 관리한다. Ajax용.
     */
    @PostMapping("/projectMilestoneSave")
    @ResponseBody
    public String projectMilestoneSave(HttpServletRequest request, MilestoneVO param) {
        if (param.getPmno() != null && !"".equals(param.getPmno())) {
            param.setPrno(getMilestone(request, param.getPmno()).getPrno());
        } else if (param.getPrno() == null || !canEdit(request, projectSvc.selectProjectOne(param.getPrno()))) {
            throw new UserError("권한이 없습니다.");
        }
        projectSvc.saveMilestone(param);
        return "OK";
    }

    @PostMapping("/projectMilestoneDelete")
    @ResponseBody
    public String projectMilestoneDelete(HttpServletRequest request, String pmno) {
        projectSvc.deleteMilestone(getMilestone(request, pmno).getPmno());
        return "OK";
    }

    private MilestoneVO getMilestone(HttpServletRequest request, String pmno) {
        MilestoneVO ret = projectSvc.selectMilestoneOne(pmno);
        if (ret == null || !canEdit(request, projectSvc.selectProjectOne(ret.getPrno()))) {
            throw new UserError("권한이 없습니다.");
        }
        return ret;
    }

    /**
     * 템플릿 목록.
     */
    @GetMapping("/projectTemplateList")
    public String projectTemplateList(HttpServletRequest request, ModelMap modelMap) {
        modelMap.addAttribute("listview", projectSvc.selectTemplateList(getUserno(request)));
        return "project/ProjectTemplateList";
    }

    /**
     * 프로젝트를 템플릿으로 저장. 참여자와 관리자. Ajax용.
     */
    @PostMapping("/projectTemplateSave")
    @ResponseBody
    public String projectTemplateSave(HttpServletRequest request, String prno, TemplateVO param) {
        if (!canAccess(request, prno)) {
            throw new UserError("권한이 없습니다.");
        }
        param.setUserno(getUserno(request));
        projectSvc.insertTemplate(param, projectSvc.selectProjectOne(prno));
        return "OK";
    }

    /**
     * 템플릿 삭제: 등록자와 관리자. Ajax용.
     */
    @PostMapping("/projectTemplateDelete")
    @ResponseBody
    public String projectTemplateDelete(HttpServletRequest request, String plno) {
        TemplateVO template = projectSvc.selectTemplateOne(plno, getUserno(request));
        if (template == null || (!isAdmin(request) && !getUserno(request).equals(template.getUserno()))) {
            throw new UserError("권한이 없습니다.");
        }
        projectSvc.deleteTemplate(plno);
        return "OK";
    }

    /**
     * 접근할 수 있는 업무. 없으면 UserError
     */
    private TaskVO getTask(HttpServletRequest request, String ptno) {
        TaskVO task = ptno == null ? null : projectSvc.selectTaskOne(ptno);
        if (task == null || !canAccess(request, task.getPrno())) {
            throw new UserError("삭제되었거나 권한이 없는 업무입니다.");
        }
        return task;
    }

    /**
     * 업무 댓글. Ajax용.
     */
    @PostMapping("/taskReplySave")
    @ResponseBody
    public String taskReplySave(HttpServletRequest request, String ptno, String trcontents) {
        projectSvc.insertTaskReply(getTask(request, ptno), getUserno(request), request.getSession().getAttribute("usernm").toString(), trcontents);
        return "OK";
    }

    @PostMapping("/taskReplyDelete")
    @ResponseBody
    public String taskReplyDelete(HttpServletRequest request, String trno) {
        projectSvc.deleteTaskReply(trno, getUserno(request));
        return "OK";
    }

    /**
     * 업무 첨부파일. Ajax용.
     */
    @PostMapping("/taskFileSave")
    @ResponseBody
    public String taskFileSave(HttpServletRequest request, String ptno, List<MultipartFile> uploadfile) {
        TaskVO task = getTask(request, ptno);
        projectSvc.insertTaskFile(task.getPtno(), getUserno(request), new FileUtil().saveAllFiles(uploadfile));
        return "OK";
    }

    /**
     * 첨부 삭제: 올린 사람, 담당자, 업무 등록자와 관리자.
     */
    @PostMapping("/taskFileDelete")
    @ResponseBody
    public String taskFileDelete(HttpServletRequest request, String fileno) {
        Field3VO file = projectSvc.selectTaskFileOwner(fileno);
        TaskVO task = getTask(request, file == null ? null : file.getField1());
        String userno = getUserno(request);
        if (!isAdmin(request) && !userno.equals(file.getField2()) && !userno.equals(task.getManagerno()) && !userno.equals(task.getUserno())) {
            throw new UserError("파일을 올린 사람만 삭제할 수 있습니다.");
        }
        projectSvc.deleteTaskFile(fileno, file, userno);
        return "OK";
    }

    /**
     * 내 업무: 모든 프로젝트의 담당 업무(mine=created면 등록한 업무).
     */
    @GetMapping("/myTaskList")
    public String myTaskList(HttpServletRequest request, TaskSearchVO searchVO, ModelMap modelMap) {
        searchVO.setUserno(getUserno(request));
        searchVO.defaultRows(30);
        searchVO.pageCalculate(projectSvc.selectMyTaskCount(searchVO));
        modelMap.addAttribute("searchVO", searchVO);
        modelMap.addAttribute("listview", projectSvc.selectMyTaskList(searchVO));
        modelMap.addAttribute("today", LocalDate.now().toString());
        return "project/MyTaskList";
    }

    private String getUserno(HttpServletRequest request) {
        return request.getSession().getAttribute("userno").toString();
    }

    private boolean isAdmin(HttpServletRequest request) {
        return "A".equals(request.getSession().getAttribute("userrole"));
    }

    /**
     * 프로젝트 수정/삭제: 등록자와 관리자.
     */
    private boolean canEdit(HttpServletRequest request, ProjectVO projectInfo) {
        return projectInfo != null && (isAdmin(request) || getUserno(request).equals(projectInfo.getUserno()));
    }

    /**
     * 조회와 업무 관리: 참여자와 관리자.
     */
    private boolean canAccess(HttpServletRequest request, String prno) {
        return prno != null && projectSvc.selectProjectOne(prno) != null 
                && (isAdmin(request) || projectSvc.isMember(prno, getUserno(request)));
    }
}
