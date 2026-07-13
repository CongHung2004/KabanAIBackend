package com.example.kanbanai.dto;

import com.example.kanbanai.entity.NotificationType;
import java.time.LocalDateTime;

public class NotificationResponse {

    private Long id;
    private Long userId;
    private Long taskId;
    private Long boardId;
    private String title;
    private String message;
    private NotificationType type;
    private Boolean isRead;
    private Boolean emailSent;
    private LocalDateTime createdAt;

    public NotificationResponse() {
    }

    public NotificationResponse(
            Long id,
            Long userId,
            Long taskId,
            Long boardId,
            String title,
            String message,
            NotificationType type,
            Boolean isRead,
            Boolean emailSent,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.taskId = taskId;
        this.boardId = boardId;
        this.title = title;
        this.message = message;
        this.type = type;
        this.isRead = isRead;
        this.emailSent = emailSent;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getTaskId() {
        return taskId;
    }

    public Long getBoardId() {
        return boardId;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public NotificationType getType() {
        return type;
    }

    public Boolean getIsRead() {
        return isRead;
    }

    public Boolean getEmailSent() {
        return emailSent;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public void setBoardId(Long boardId) {
        this.boardId = boardId;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public void setIsRead(Boolean read) {
        isRead = read;
    }

    public void setEmailSent(Boolean emailSent) {
        this.emailSent = emailSent;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}