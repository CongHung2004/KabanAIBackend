package com.example.kanbanai.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BoardMemberResponse {
    private Long boardId;
    private Long userId;
    private String username;
    private String fullName;
    private String email;
    private String memberRole;
    private String joinedAt;
}