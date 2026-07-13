package com.example.kanbanai.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AddBoardMemberRequest {

    @NotNull(message = "Board id is required")
    private Long boardId;

    @Email(message = "Email is invalid")
    @NotBlank(message = "Email is required")
    private String email;

    private String memberRole;
}