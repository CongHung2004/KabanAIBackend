package com.example.kanbanai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class TaskAttachmentResponse {

    private Long id;

    private Long taskId;

    private Long uploadedById;

    private String uploadedByUsername;

    private String originalFileName;

    private String fileType;

    private Long fileSize;

    private String uploadedAt;
}