package com.example.kanbanai.service;

import com.example.kanbanai.dto.CreateTaskCommentRequest;
import com.example.kanbanai.dto.TaskCommentResponse;
import com.example.kanbanai.dto.UpdateTaskCommentRequest;
import com.example.kanbanai.entity.Board;
import com.example.kanbanai.entity.Role;
import com.example.kanbanai.entity.Task;
import com.example.kanbanai.entity.TaskComment;
import com.example.kanbanai.entity.User;
import com.example.kanbanai.repository.BoardMemberRepository;
import com.example.kanbanai.repository.TaskCommentRepository;
import com.example.kanbanai.repository.TaskRepository;
import com.example.kanbanai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskCommentService {

    private final TaskCommentRepository taskCommentRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final BoardMemberRepository boardMemberRepository;

    public List<TaskCommentResponse> getAllComments() {
        User currentUser = getCurrentUser();

        if (!hasRole(currentUser, "ADMIN")) {
            throw new RuntimeException("You do not have permission to view all comments");
        }

        return taskCommentRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public TaskCommentResponse getCommentById(Long id) {
        TaskComment taskComment = findTaskCommentEntityById(id);
        validateCanViewBoard(taskComment.getTask().getBoard());
        return mapToResponse(taskComment);
    }

    public List<TaskCommentResponse> getCommentsByTaskId(Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("Task not found with id: " + taskId));

        validateCanViewBoard(task.getBoard());

        return taskCommentRepository.findByTask_IdOrderByCreatedAtAsc(task.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<TaskCommentResponse> getCommentsByUserId(Long userId) {
        User currentUser = getCurrentUser();

        if (!hasRole(currentUser, "ADMIN") && !currentUser.getId().equals(userId)) {
            throw new RuntimeException("You do not have permission to view comments of this user");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        return taskCommentRepository.findByUser_IdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public TaskCommentResponse createComment(CreateTaskCommentRequest request) {
        Task task = taskRepository.findById(request.getTaskId())
                .orElseThrow(() -> new RuntimeException("Task not found with id: " + request.getTaskId()));

        validateCanComment(task.getBoard());

        User currentUser = getCurrentUser();

        TaskComment taskComment = TaskComment.builder()
                .task(task)
                .user(currentUser)
                .content(request.getContent())
                .createdAt(LocalDateTime.now())
                .updatedAt(null)
                .build();

        TaskComment savedComment = taskCommentRepository.save(taskComment);
        return mapToResponse(savedComment);
    }

    public TaskCommentResponse updateComment(Long id, UpdateTaskCommentRequest request) {
        TaskComment taskComment = findTaskCommentEntityById(id);
        validateCanModifyComment(taskComment);

        taskComment.setContent(request.getContent());
        taskComment.setUpdatedAt(LocalDateTime.now());

        TaskComment updatedComment = taskCommentRepository.save(taskComment);
        return mapToResponse(updatedComment);
    }

    public String deleteComment(Long id) {
        TaskComment taskComment = findTaskCommentEntityById(id);
        validateCanDeleteComment(taskComment);

        taskCommentRepository.delete(taskComment);
        return "Delete comment successfully";
    }

    private TaskComment findTaskCommentEntityById(Long id) {
        return taskCommentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task comment not found with id: " + id));
    }

    private TaskCommentResponse mapToResponse(TaskComment taskComment) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        return TaskCommentResponse.builder()
                .id(taskComment.getId())
                .taskId(taskComment.getTask().getId())
                .taskTitle(taskComment.getTask().getTitle())
                .userId(taskComment.getUser().getId())
                .username(taskComment.getUser().getUsername())
                .fullName(taskComment.getUser().getFullName())
                .content(taskComment.getContent())
                .createdAt(taskComment.getCreatedAt().format(formatter))
                .updatedAt(taskComment.getUpdatedAt() != null
                        ? taskComment.getUpdatedAt().format(formatter)
                        : null)
                .build();
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();

        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Current user not found"));
    }

    private boolean hasRole(User user, String roleName) {
        return user.getRoles()
                .stream()
                .map(Role::getName)
                .anyMatch(role -> role.equalsIgnoreCase(roleName));
    }

    private boolean isBoardOwner(Board board, User user) {
        return board.getOwner().getId().equals(user.getId());
    }

    private boolean isBoardMember(Board board, User user) {
        return boardMemberRepository.existsByBoard_IdAndUser_Id(board.getId(), user.getId());
    }

    private void validateCanViewBoard(Board board) {
        User currentUser = getCurrentUser();

        if (hasRole(currentUser, "ADMIN")) return;
        if (isBoardOwner(board, currentUser)) return;
        if (isBoardMember(board, currentUser)) return;

        throw new RuntimeException("You do not have permission to view comments in this board");
    }

    private void validateCanComment(Board board) {
        User currentUser = getCurrentUser();

        if (hasRole(currentUser, "ADMIN")) return;
        if (isBoardOwner(board, currentUser)) return;
        if (isBoardMember(board, currentUser)) return;

        throw new RuntimeException("You do not have permission to comment in this board");
    }

    private void validateCanModifyComment(TaskComment taskComment) {
        User currentUser = getCurrentUser();

        if (hasRole(currentUser, "ADMIN")) return;
        if (taskComment.getUser().getId().equals(currentUser.getId())) return;

        throw new RuntimeException("You do not have permission to update this comment");
    }

    private void validateCanDeleteComment(TaskComment taskComment) {
        User currentUser = getCurrentUser();

        if (hasRole(currentUser, "ADMIN")) return;
        if (taskComment.getUser().getId().equals(currentUser.getId())) return;
        if (isBoardOwner(taskComment.getTask().getBoard(), currentUser)) return;

        throw new RuntimeException("You do not have permission to delete this comment");
    }
}