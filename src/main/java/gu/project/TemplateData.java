package gu.project;

import java.util.List;

/**
 * 템플릿의 내용. 날짜는 프로젝트 시작일부터의 일수로 저장하고, 업무와 마일스톤은 목록의 순서(0부터)로 가리킨다. 담당자는 저장하지 않는다.
 */
public record TemplateData(String contents, Integer days, List<Milestone> milestones, List<Task> tasks) {
    public record Milestone(String title, Integer day) {
    }

    public record Task(String title, String contents, String priority, Integer start, Integer due, String planhour, Integer parent, Integer milestone, List<Integer> prevs) {
    }
}
