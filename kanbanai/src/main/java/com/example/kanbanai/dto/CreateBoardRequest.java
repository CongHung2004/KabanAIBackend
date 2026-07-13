package com.example.kanbanai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateBoardRequest {

    @NotBlank(message = "Board name is required")
    private String name;

    private String description;

    @NotBlank(message = "Visibility is required")
    private String visibility;
}