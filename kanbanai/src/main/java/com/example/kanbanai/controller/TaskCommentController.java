package com.example.kanbanai.controller;

import com.example.kanbanai.dto.CreateTaskCommentRequest;
import com.example.kanbanai.dto.TaskCommentResponse;
import com.example.kanbanai.dto.UpdateTaskCommentRequest;
import com.example.kanbanai.service.TaskCommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/task-comments")
@RequiredArgsConstructor
public class TaskCommentController {

    private final TaskCommentService taskCommentService;

    @GetMapping
    public List<TaskCommentResponse> getAllComments() {
        return taskCommentService.getAllComments();
    }

    @GetMapping("/{id}")
    public TaskCommentResponse getCommentById(@PathVariable Long id) {
        return taskCommentService.getCommentById(id);
    }

    @GetMapping("/task/{taskId}")
    public List<TaskCommentResponse> getCommentsByTaskId(@PathVariable Long taskId) {
        return taskCommentService.getCommentsByTaskId(taskId);
    }

    @GetMapping("/user/{userId}")
    public List<TaskCommentResponse> getCommentsByUserId(@PathVariable Long userId) {
        return taskCommentService.getCommentsByUserId(userId);
    }

    @PostMapping
    public TaskCommentResponse createComment(@Valid @RequestBody CreateTaskCommentRequest request) {
        return taskCommentService.createComment(request);
    }

    @PutMapping("/{id}")
    public TaskCommentResponse updateComment(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskCommentRequest request
    ) {
        return taskCommentService.updateComment(id, request);
    }

    @DeleteMapping("/{id}")
    public String deleteComment(@PathVariable Long id) {
        return taskCommentService.deleteComment(id);
    }
}