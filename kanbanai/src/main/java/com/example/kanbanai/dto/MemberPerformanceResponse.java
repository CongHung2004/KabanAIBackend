package com.example.kanbanai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class MemberPerformanceResponse {

    private Long userId;

    private String username;

    private String fullName;

    private String email;

    private Long assignedTasks;

    private Long doneTasks;

    private Long todoTasks;

    private Long inProgressTasks;

    private Long reviewTasks;

    private Long overdueTasks;

    private Long onTimeTasks;

    private Long lateTasks;

    private Double completionRate;

    private String performanceLabel;
}