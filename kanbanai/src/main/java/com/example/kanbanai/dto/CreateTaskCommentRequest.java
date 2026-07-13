package com.example.kanbanai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateTaskCommentRequest {

    @NotNull(message = "Task id is required")
    private Long taskId;

    @NotBlank(message = "Content is required")
    private String content;
}