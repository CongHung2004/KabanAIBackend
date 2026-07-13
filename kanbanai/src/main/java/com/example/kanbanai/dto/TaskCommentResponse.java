package com.example.kanbanai.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class TaskCommentResponse {
    private Long id;
    private Long taskId;
    private String taskTitle;
    private Long userId;
    private String username;
    private String fullName;
    private String content;
    private String createdAt;
    private String updatedAt;
}