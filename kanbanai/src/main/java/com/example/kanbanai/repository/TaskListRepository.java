package com.example.kanbanai.repository;

import com.example.kanbanai.entity.TaskList;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskListRepository extends JpaRepository<TaskList, Long> {

    List<TaskList> findByBoard_IdOrderByPositionAsc(Long boardId);

    boolean existsByBoard_IdAndName(Long boardId, String name);

    void deleteByBoard_Id(Long boardId);
}