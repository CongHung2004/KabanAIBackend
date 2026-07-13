package com.example.kanbanai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateUserStatusRequest {

    @NotBlank(message = "Trạng thái tài khoản không được để trống")
    private String status;
}