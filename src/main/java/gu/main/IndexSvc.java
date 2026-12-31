package gu.main;

import java.util.List;

import org.springframework.stereotype.Service;

import gu.project.ProjectMapper;
import gu.schedule.ScheduleMapper;

@Service
public class IndexSvc {

    private final IndexMapper indexMapper;
    private final ProjectMapper projectMapper;
    private final ScheduleMapper scheduleMapper;

    public IndexSvc(IndexMapper indexMapper, ProjectMapper projectMapper, ScheduleMapper scheduleMapper) {
        this.indexMapper = indexMapper;
        this.projectMapper = projectMapper;
        this.scheduleMapper = scheduleMapper;
    }    
        

    public List<?> selectRecentNews(String userno) {
        return indexMapper.selectRecentNews(userno);
    }
    
    public List<?> selectTimeLine(String userno) {
        return indexMapper.selectTimeLine(userno);
    }
    
    public List<?> selectNoticeListTop5(String userno) {
        return indexMapper.selectNoticeListTop5(userno);
    }

    /**
     * 진행 중인 내 기안 수.
     */
    public Integer selectMySignCount(String userno) {
        return indexMapper.selectMySignCount(userno);
    }

    /**
     * 참여한 결재 문서 최근 6건.
     */
    public List<?> selectRecentSign(String userno) {
        return indexMapper.selectRecentSign(userno);
    }

    /**
     * 오늘의 공유(회사/부서) 일정 수.
     */
    public Integer selectTodayScheduleCount(String userno) {
        return scheduleMapper.selectTodayScheduleCount(userno);
    }

    /**
     * 다가오는 일정 5건.
     */
    public List<?> selectUpcomingScheduleList(String userno) {
        return scheduleMapper.selectUpcomingScheduleList(userno);
    }

    /**
     * 진행 중인 참여 프로젝트 수.
     */
    public Integer selectMyProjectCount(String userno) {
        return projectMapper.selectMyProjectCount(userno);
    }

    /**
     * 참여 프로젝트 최근 3건.
     */
    public List<?> selectRecentProject(String userno) {
        return projectMapper.selectRecentProject(userno);
    }
    
}
