package com.example.kanbanai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class BoardReportResponse {

    private Long boardId;

    private String boardName;

    private Long totalTasks;

    private Long todoTasks;

    private Long inProgressTasks;

    private Long reviewTasks;

    private Long doneTasks;

    private Long overdueTasks;

    private Long onTimeTasks;

    private Long lateTasks;

    private Double completionRate;

    private Boolean completed;

    private String summary;

    private List<MemberPerformanceResponse> memberReports;
}