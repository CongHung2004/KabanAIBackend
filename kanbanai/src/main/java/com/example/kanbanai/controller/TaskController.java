package com.example.kanbanai.controller;

import com.example.kanbanai.dto.CreateTaskRequest;
import com.example.kanbanai.dto.MoveTaskRequest;
import com.example.kanbanai.dto.TaskResponse;
import com.example.kanbanai.dto.UpdateTaskRequest;
import com.example.kanbanai.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @GetMapping
    public List<TaskResponse> getAllTasks() {
        return taskService.getAllTasks();
    }

    @GetMapping("/{id}")
    public TaskResponse getTaskById(@PathVariable Long id) {
        return taskService.getTaskById(id);
    }

    @GetMapping("/board/{boardId}")
    public List<TaskResponse> getTasksByBoardId(@PathVariable Long boardId) {
        return taskService.getTasksByBoardId(boardId);
    }

    @GetMapping("/task-list/{taskListId}")
    public List<TaskResponse> getTasksByTaskListId(@PathVariable Long taskListId) {
        return taskService.getTasksByTaskListId(taskListId);
    }

    @PostMapping
    public TaskResponse createTask(@Valid @RequestBody CreateTaskRequest request) {
        return taskService.createTask(request);
    }

    @PutMapping("/{id}")
    public TaskResponse updateTask(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskRequest request
    ) {
        return taskService.updateTask(id, request);
    }

    @PatchMapping("/{id}/move")
    public TaskResponse moveTask(
            @PathVariable Long id,
            @Valid @RequestBody MoveTaskRequest request
    ) {
        return taskService.moveTask(id, request);
    }

    @DeleteMapping("/{id}")
    public String deleteTask(@PathVariable Long id) {
        return taskService.deleteTask(id);
    }
}