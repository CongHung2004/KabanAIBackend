package com.example.kanbanai.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateTaskRequest {

    @NotNull(message = "Task list id is required")
    private Long taskListId;

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    private String priority;

    private String status;

    private String startDate;

    private String dueDate;

    @NotNull(message = "Position is required")
    @Min(value = 0, message = "Position must be greater than or equal to 0")
    private Integer position;

    private Long assignedTo;
}