package com.example.kanbanai.repository;

import com.example.kanbanai.entity.Task;
import com.example.kanbanai.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByBoard_IdOrderByPositionAsc(Long boardId);

    List<Task> findByTaskList_IdOrderByPositionAsc(Long taskListId);

    void deleteByBoard_Id(Long boardId);

    void deleteByTaskList_Id(Long taskListId);

    List<Task> findByDueDateBetweenAndStatusNotAndAssignedToIsNotNull(
            LocalDateTime startDate,
            LocalDateTime endDate,
            TaskStatus status
    );

    List<Task> findByDueDateBeforeAndStatusNotAndAssignedToIsNotNull(
            LocalDateTime dueDate,
            TaskStatus status
    );
}