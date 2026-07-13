package com.example.kanbanai.repository;

import com.example.kanbanai.entity.TaskComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskCommentRepository extends JpaRepository<TaskComment, Long> {

    List<TaskComment> findByTask_IdOrderByCreatedAtAsc(Long taskId);

    List<TaskComment> findByUser_IdOrderByCreatedAtDesc(Long userId);

    void deleteByTask_Id(Long taskId);

    void deleteByTask_IdIn(List<Long> taskIds);
}