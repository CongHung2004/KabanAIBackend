package com.example.kanbanai.service;

import com.example.kanbanai.dto.NotificationResponse;
import com.example.kanbanai.entity.Notification;
import com.example.kanbanai.entity.NotificationType;
import com.example.kanbanai.entity.Task;
import com.example.kanbanai.entity.User;
import com.example.kanbanai.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;

    public NotificationService(
            NotificationRepository notificationRepository,
            EmailService emailService
    ) {
        this.notificationRepository = notificationRepository;
        this.emailService = emailService;
    }

    public List<NotificationResponse> getMyNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public long countUnread(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        if (!notification.getUserId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }

        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> notifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);

        for (Notification notification : notifications) {
            notification.setIsRead(true);
        }

        notificationRepository.saveAll(notifications);
    }

    @Transactional
    public void deleteNotification(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        if (!notification.getUserId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }

        notificationRepository.delete(notification);
    }

    @Transactional
    public void deleteAllReadNotifications(Long userId) {
        notificationRepository.deleteByUserIdAndIsReadTrue(userId);
    }

    @Transactional
    public void createTaskAssignedNotification(Task task, User assignedUser) {
        if (task == null || assignedUser == null) {
            return;
        }

        String title = "Bạn vừa được giao một công việc mới";
        String message = "Bạn vừa được giao task \"" + safe(task.getTitle()) + "\".";

        Notification notification = new Notification(
                assignedUser.getId(),
                task.getId(),
                task.getBoard() != null ? task.getBoard().getId() : null,
                title,
                message,
                NotificationType.TASK_ASSIGNED
        );

        notificationRepository.save(notification);

        try {
            emailService.sendTaskAssignedEmail(assignedUser, task);
            notification.setEmailSent(true);
        } catch (Exception e) {
            notification.setEmailSent(false);
        }

        notificationRepository.save(notification);
    }

    @Transactional
    public void createDueSoonNotification(Task task) {
        if (task == null || task.getAssignedTo() == null || task.getDueDate() == null) {
            return;
        }

        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();

        boolean exists = notificationRepository.existsByUserIdAndTaskIdAndTypeAndCreatedAtAfter(
                task.getAssignedTo().getId(),
                task.getId(),
                NotificationType.TASK_DUE_SOON,
                todayStart
        );

        if (exists) {
            return;
        }

        String title = "Task của bạn sắp hết hạn";
        String message = "Task \"" + safe(task.getTitle()) + "\" sắp hết hạn vào ngày " + task.getDueDate() + ".";

        Notification notification = new Notification(
                task.getAssignedTo().getId(),
                task.getId(),
                task.getBoard() != null ? task.getBoard().getId() : null,
                title,
                message,
                NotificationType.TASK_DUE_SOON
        );

        notificationRepository.save(notification);

        try {
            emailService.sendTaskDueSoonEmail(task.getAssignedTo(), task);
            notification.setEmailSent(true);
        } catch (Exception e) {
            notification.setEmailSent(false);
        }

        notificationRepository.save(notification);
    }

    @Transactional
    public void createOverdueNotification(Task task) {
        if (task == null || task.getAssignedTo() == null || task.getDueDate() == null) {
            return;
        }

        LocalDateTime todayStart = LocalDateTime.now().toLocalDate().atStartOfDay();

        boolean exists = notificationRepository.existsByUserIdAndTaskIdAndTypeAndCreatedAtAfter(
                task.getAssignedTo().getId(),
                task.getId(),
                NotificationType.TASK_OVERDUE,
                todayStart
        );

        if (exists) {
            return;
        }

        String title = "Task của bạn đã hết hạn";
        String message = "Task \"" + safe(task.getTitle()) + "\" đã quá hạn. Vui lòng kiểm tra và cập nhật tiến độ.";

        Notification notification = new Notification(
                task.getAssignedTo().getId(),
                task.getId(),
                task.getBoard() != null ? task.getBoard().getId() : null,
                title,
                message,
                NotificationType.TASK_OVERDUE
        );

        notificationRepository.save(notification);

        try {
            emailService.sendTaskOverdueEmail(task.getAssignedTo(), task);
            notification.setEmailSent(true);
        } catch (Exception e) {
            notification.setEmailSent(false);
        }

        notificationRepository.save(notification);
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getUserId(),
                notification.getTaskId(),
                notification.getBoardId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getType(),
                notification.getIsRead(),
                notification.getEmailSent(),
                notification.getCreatedAt()
        );
    }

    private String safe(String value) {
        if (value == null || value.isBlank()) {
            return "Chưa có tiêu đề";
        }

        return value;
    }
}