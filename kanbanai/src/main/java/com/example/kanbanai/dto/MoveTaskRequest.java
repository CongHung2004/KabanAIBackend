package com.example.kanbanai.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MoveTaskRequest {

    @NotNull(message = "Task list id is required")
    private Long taskListId;

    @NotNull(message = "Position is required")
    @Min(value = 0, message = "Position must be greater than or equal to 0")
    private Integer position;

    private String status;
}