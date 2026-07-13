package com.example.kanbanai.service;

import com.example.kanbanai.entity.Task;
import com.example.kanbanai.entity.TaskStatus;
import com.example.kanbanai.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationScheduler {

    private final TaskRepository taskRepository;
    private final NotificationService notificationService;

    /*
     * Chạy mỗi 5 phút để kiểm tra task sắp hết hạn và quá hạn.
     * fixedRate = 300000 ms = 5 phút.
     */
    @Scheduled(fixedRate = 300000)
    public void checkTaskDeadlines() {
        checkDueSoonTasks();
        checkOverdueTasks();
    }

    private void checkDueSoonTasks() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next24Hours = now.plusHours(24);

        List<Task> dueSoonTasks =
                taskRepository.findByDueDateBetweenAndStatusNotAndAssignedToIsNotNull(
                        now,
                        next24Hours,
                        TaskStatus.DONE
                );

        for (Task task : dueSoonTasks) {
            notificationService.createDueSoonNotification(task);
        }
    }

    private void checkOverdueTasks() {
        LocalDateTime now = LocalDateTime.now();

        List<Task> overdueTasks =
                taskRepository.findByDueDateBeforeAndStatusNotAndAssignedToIsNotNull(
                        now,
                        TaskStatus.DONE
                );

        for (Task task : overdueTasks) {
            notificationService.createOverdueNotification(task);
        }
    }
}