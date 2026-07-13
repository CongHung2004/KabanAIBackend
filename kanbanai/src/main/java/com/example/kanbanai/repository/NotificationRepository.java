package com.example.kanbanai.repository;

import com.example.kanbanai.entity.Notification;
import com.example.kanbanai.entity.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByUserIdAndIsReadFalse(Long userId);

    boolean existsByUserIdAndTaskIdAndTypeAndCreatedAtAfter(
            Long userId,
            Long taskId,
            NotificationType type,
            LocalDateTime createdAt
    );

    void deleteByUserIdAndIsReadTrue(Long userId);
}