package com.example.kanbanai.controller;

import com.example.kanbanai.dto.CreateTaskListRequest;
import com.example.kanbanai.dto.TaskListResponse;
import com.example.kanbanai.dto.UpdateTaskListRequest;
import com.example.kanbanai.service.TaskListService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/task-lists")
@RequiredArgsConstructor
public class TaskListController {

    private final TaskListService taskListService;

    @GetMapping
    public List<TaskListResponse> getAllTaskLists() {
        return taskListService.getAllTaskLists();
    }

    @GetMapping("/{id}")
    public TaskListResponse getTaskListById(@PathVariable Long id) {
        return taskListService.getTaskListById(id);
    }

    @GetMapping("/board/{boardId}")
    public List<TaskListResponse> getTaskListsByBoardId(@PathVariable Long boardId) {
        return taskListService.getTaskListsByBoardId(boardId);
    }

    @PostMapping
    public TaskListResponse createTaskList(@Valid @RequestBody CreateTaskListRequest request) {
        return taskListService.createTaskList(request);
    }

    @PutMapping("/{id}")
    public TaskListResponse updateTaskList(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskListRequest request
    ) {
        return taskListService.updateTaskList(id, request);
    }

    @DeleteMapping("/{id}")
    public String deleteTaskList(@PathVariable Long id) {
        return taskListService.deleteTaskList(id);
    }
}