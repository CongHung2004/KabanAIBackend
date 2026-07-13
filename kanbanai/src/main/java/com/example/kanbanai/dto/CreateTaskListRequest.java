package com.example.kanbanai.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateTaskListRequest {

    @NotNull(message = "Board id is required")
    private Long boardId;

    @NotBlank(message = "Task list name is required")
    private String name;
    @NotNull(message = "Position is required")
    @Min(value = 0, message = "Position must be greater than or equal to 0")
    private Integer position;

    private String colorCode;
}