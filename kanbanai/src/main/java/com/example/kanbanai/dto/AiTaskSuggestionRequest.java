package com.example.kanbanai.dto;

import lombok.Data;

@Data
public class AiTaskSuggestionRequest {
    private Long boardId;
    private String goal;
    private Integer numberOfTasks;
}