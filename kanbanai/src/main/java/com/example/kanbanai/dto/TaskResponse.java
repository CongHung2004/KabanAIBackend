package com.example.kanbanai.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class TaskResponse {
    private Long id;
    private Long taskListId;
    private String taskListName;
    private Long boardId;
    private String boardName;
    private String title;
    private String description;
    private String priority;
    private String status;
    private String startDate;
    private String dueDate;
    private Integer position;
    private Long createdById;
    private String createdByUsername;
    private Long assignedToId;
    private String assignedToUsername;
    private Boolean isAiGenerated;
    private String completedAt;
    private String createdAt;
    private String updatedAt;
}