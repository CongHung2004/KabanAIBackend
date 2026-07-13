package com.example.kanbanai.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BoardResponse {
    private Long id;
    private String name;
    private String description;
    private Long ownerId;
    private String ownerUsername;
    private String ownerFullName;
    private String visibility;
    private String createdAt;
    private String updatedAt;
}