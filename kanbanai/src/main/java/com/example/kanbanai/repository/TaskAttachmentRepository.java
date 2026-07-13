package com.example.kanbanai.repository;

import com.example.kanbanai.entity.TaskAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskAttachmentRepository extends JpaRepository<TaskAttachment, Long> {

    List<TaskAttachment> findByTask_IdOrderByUploadedAtDesc(Long taskId);

    List<TaskAttachment> findByTask_IdIn(List<Long> taskIds);

    void deleteByTask_Id(Long taskId);

    void deleteByTask_IdIn(List<Long> taskIds);
}