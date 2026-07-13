package com.example.kanbanai.controller;

import com.example.kanbanai.dto.NotificationResponse;
import com.example.kanbanai.entity.User;
import com.example.kanbanai.repository.UserRepository;
import com.example.kanbanai.service.NotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "*")
public class NotificationController {

    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public NotificationController(
            NotificationService notificationService,
            UserRepository userRepository
    ) {
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    @GetMapping("/my")
    public List<NotificationResponse> getMyNotifications(Authentication authentication) {
        User currentUser = getCurrentUser(authentication);
        return notificationService.getMyNotifications(currentUser.getId());
    }

    @GetMapping("/unread-count")
    public Map<String, Long> countUnread(Authentication authentication) {
        User currentUser = getCurrentUser(authentication);
        long count = notificationService.countUnread(currentUser.getId());
        return Map.of("count", count);
    }

    @PutMapping("/{id}/read")
    public Map<String, String> markAsRead(
            @PathVariable Long id,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);
        notificationService.markAsRead(id, currentUser.getId());
        return Map.of("message", "Đã đánh dấu thông báo là đã đọc.");
    }

    @PutMapping("/read-all")
    public Map<String, String> markAllAsRead(Authentication authentication) {
        User currentUser = getCurrentUser(authentication);
        notificationService.markAllAsRead(currentUser.getId());
        return Map.of("message", "Đã đánh dấu tất cả thông báo là đã đọc.");
    }

    @DeleteMapping("/{id}")
    public Map<String, String> deleteNotification(
            @PathVariable Long id,
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);
        notificationService.deleteNotification(id, currentUser.getId());
        return Map.of("message", "Đã xóa thông báo.");
    }

    @DeleteMapping("/read")
    public Map<String, String> deleteAllReadNotifications(Authentication authentication) {
        User currentUser = getCurrentUser(authentication);
        notificationService.deleteAllReadNotifications(currentUser.getId());
        return Map.of("message", "Đã xóa tất cả thông báo đã đọc.");
    }

    private User getCurrentUser(Authentication authentication) {
        String username = authentication.getName();

        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
}