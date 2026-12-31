package gu.project;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import gu.common.Field3VO;
import gu.common.FileVO;
import gu.common.SearchVO;
import gu.member.UserVO;

/**
 * SQL은 resources/sql/project.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface ProjectMapper {
    Integer selectProjectCount(SearchVO param);
    List<ProjectVO> selectProjectList(SearchVO param);
    List<ProjectVO> selectRecentProject(String value);
    Integer selectMyProjectCount(String value);
    ProjectVO selectProjectOne(String value);
    List<UserVO> selectProjectMember(String value);
    Integer selectProjectMemberCount(Field3VO param);
    int insertProject(ProjectVO param);
    int updateProject(ProjectVO param);
    int updateProjectDate(String value);
    int deleteProject(String value);
    int deleteProjectMember(String value);
    int insertProjectMember(Field3VO param);
    int updateTaskManagerClear(String value);
    List<TaskVO> selectTaskList(String value);
    TaskVO selectTaskOne(String value);
    int insertTask(TaskVO param);
    int updateTask(TaskVO param);
    int updateTaskStatus(TaskVO param);
    int deleteTask(String value);
    int updateTaskParentClear(String value);
    List<TaskVO> selectSubTaskList(String value);
    List<TaskReplyVO> selectTaskReplyList(String value);
    int insertTaskReply(TaskReplyVO param);
    int deleteTaskReply(TaskReplyVO param);
    List<FileVO> selectTaskFileList(String value);
    int insertTaskFile(Map<String, ?> param);
    Field3VO selectTaskFileOwner(String value);
    int deleteTaskFile(String value);
    Integer selectMyTaskCount(TaskSearchVO param);
    List<TaskVO> selectMyTaskList(TaskSearchVO param);
    List<TaskVO> selectDueTaskList();
    int updateTaskDueAlert(TaskVO param);
    List<Field3VO> selectTaskLinkList(String value);
    int insertTaskLink(Field3VO param);
    int deleteTaskLink(Field3VO param);
    int deleteTaskLinkAll(String value);
    List<TaskVO> selectReadyTaskList(String value);
    List<MilestoneVO> selectMilestoneList(String value);
    MilestoneVO selectMilestoneOne(String value);
    int insertMilestone(MilestoneVO param);
    int updateMilestone(MilestoneVO param);
    int updateTaskMilestoneClear(String value);
    int deleteMilestone(String value);
    List<TaskTimeVO> selectTaskTimeList(String value);
    List<TaskTimeVO> selectProjectTimeList(String value);
    BigDecimal selectDayHour(TaskTimeVO param);
    int insertTaskTime(TaskTimeVO param);
    int deleteTaskTime(Field3VO param);
    List<TemplateVO> selectTemplateList(String value);
    TemplateVO selectTemplateOne(Field3VO param);
    int insertTemplate(TemplateVO param);
    int deleteTemplate(String value);
}
