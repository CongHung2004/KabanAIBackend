package com.example.kanbanai.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class TaskListResponse {
    private Long id;
    private Long boardId;
    private String boardName;
    private String name;
    private Integer position;
    private String colorCode;
    private String createdAt;
}