package com.example.kanbanai.service;

import com.example.kanbanai.dto.CreateTaskRequest;
import com.example.kanbanai.dto.MoveTaskRequest;
import com.example.kanbanai.dto.TaskResponse;
import com.example.kanbanai.dto.UpdateTaskRequest;
import com.example.kanbanai.entity.*;
import com.example.kanbanai.repository.BoardMemberRepository;
import com.example.kanbanai.repository.BoardRepository;
import com.example.kanbanai.repository.TaskAttachmentRepository;
import com.example.kanbanai.repository.TaskCommentRepository;
import com.example.kanbanai.repository.TaskListRepository;
import com.example.kanbanai.repository.TaskRepository;
import com.example.kanbanai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskListRepository taskListRepository;
    private final BoardRepository boardRepository;
    private final UserRepository userRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final TaskAttachmentRepository taskAttachmentRepository;
    private final TaskCommentRepository taskCommentRepository;

    private final NotificationService notificationService;

    public List<TaskResponse> getAllTasks() {
        User currentUser = getCurrentUser();

        if (hasRole(currentUser, "ADMIN")) {
            return taskRepository.findAll()
                    .stream()
                    .map(this::mapToResponse)
                    .toList();
        }

        List<Long> accessibleBoardIds = getAccessibleBoardIds(currentUser);

        return taskRepository.findAll()
                .stream()
                .filter(task -> accessibleBoardIds.contains(task.getBoard().getId()))
                .map(this::mapToResponse)
                .toList();
    }

    public TaskResponse getTaskById(Long id) {
        Task task = findTaskEntityById(id);
        validateCanViewBoard(task.getBoard());
        return mapToResponse(task);
    }

    public List<TaskResponse> getTasksByBoardId(Long boardId) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new RuntimeException("Board not found with id: " + boardId));

        validateCanViewBoard(board);

        return taskRepository.findByBoard_IdOrderByPositionAsc(board.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<TaskResponse> getTasksByTaskListId(Long taskListId) {
        TaskList taskList = taskListRepository.findById(taskListId)
                .orElseThrow(() -> new RuntimeException("Task list not found with id: " + taskListId));

        validateCanViewBoard(taskList.getBoard());

        return taskRepository.findByTaskList_IdOrderByPositionAsc(taskList.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public TaskResponse createTask(CreateTaskRequest request) {
        Board board = boardRepository.findById(request.getBoardId())
                .orElseThrow(() -> new RuntimeException("Board not found with id: " + request.getBoardId()));

        validateCanWorkWithTasks(board);

        TaskList taskList = taskListRepository.findById(request.getTaskListId())
                .orElseThrow(() -> new RuntimeException("Task list not found with id: " + request.getTaskListId()));

        if (!taskList.getBoard().getId().equals(board.getId())) {
            throw new RuntimeException("Task list does not belong to the selected board");
        }

        User currentUser = getCurrentUser();

        User assignedTo = null;
        if (request.getAssignedTo() != null) {
            assignedTo = userRepository.findById(request.getAssignedTo())
                    .orElseThrow(() -> new RuntimeException("Assigned user not found with id: " + request.getAssignedTo()));
        }

        TaskStatus status = parseStatus(request.getStatus());
        LocalDateTime completedAt = status == TaskStatus.DONE ? LocalDateTime.now() : null;

        Task task = Task.builder()
                .taskList(taskList)
                .board(board)
                .title(request.getTitle())
                .description(request.getDescription())
                .priority(parsePriority(request.getPriority()))
                .status(status)
                .startDate(parseDateTime(request.getStartDate()))
                .dueDate(parseDateTime(request.getDueDate()))
                .position(request.getPosition())
                .createdBy(currentUser)
                .assignedTo(assignedTo)
                .isAiGenerated(request.getIsAiGenerated() != null ? request.getIsAiGenerated() : false)
                .completedAt(completedAt)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        validateDates(task.getStartDate(), task.getDueDate());

        Task savedTask = taskRepository.save(task);

        if (assignedTo != null) {
            notificationService.createTaskAssignedNotification(savedTask, assignedTo);
        }

        return mapToResponse(savedTask);
    }

    public TaskResponse updateTask(Long id, UpdateTaskRequest request) {
        Task task = findTaskEntityById(id);
        validateCanWorkWithTasks(task.getBoard());

        Long oldAssignedUserId = task.getAssignedTo() != null
                ? task.getAssignedTo().getId()
                : null;

        TaskList taskList = taskListRepository.findById(request.getTaskListId())
                .orElseThrow(() -> new RuntimeException("Task list not found with id: " + request.getTaskListId()));

        if (!taskList.getBoard().getId().equals(task.getBoard().getId())) {
            throw new RuntimeException("Task list does not belong to the same board as the task");
        }

        User assignedTo = null;
        if (request.getAssignedTo() != null) {
            assignedTo = userRepository.findById(request.getAssignedTo())
                    .orElseThrow(() -> new RuntimeException("Assigned user not found with id: " + request.getAssignedTo()));
        }

        TaskStatus status = parseStatus(request.getStatus());

        task.setTaskList(taskList);
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setPriority(parsePriority(request.getPriority()));
        task.setStatus(status);
        task.setStartDate(parseDateTime(request.getStartDate()));
        task.setDueDate(parseDateTime(request.getDueDate()));
        task.setPosition(request.getPosition());
        task.setAssignedTo(assignedTo);
        task.setUpdatedAt(LocalDateTime.now());

        validateDates(task.getStartDate(), task.getDueDate());

        if (status == TaskStatus.DONE && task.getCompletedAt() == null) {
            task.setCompletedAt(LocalDateTime.now());
        }

        if (status != TaskStatus.DONE) {
            task.setCompletedAt(null);
        }

        Task updatedTask = taskRepository.save(task);

        Long newAssignedUserId = assignedTo != null
                ? assignedTo.getId()
                : null;

        boolean isNewAssignedUser =
                newAssignedUserId != null &&
                        !newAssignedUserId.equals(oldAssignedUserId);

        if (isNewAssignedUser) {
            notificationService.createTaskAssignedNotification(updatedTask, assignedTo);
        }

        return mapToResponse(updatedTask);
    }

    public TaskResponse moveTask(Long id, MoveTaskRequest request) {
        Task task = findTaskEntityById(id);
        validateCanMoveTask(task);

        TaskList taskList = taskListRepository.findById(request.getTaskListId())
                .orElseThrow(() -> new RuntimeException("Task list not found with id: " + request.getTaskListId()));

        if (!taskList.getBoard().getId().equals(task.getBoard().getId())) {
            throw new RuntimeException("Task list does not belong to the same board as the task");
        }

        TaskStatus status = parseStatus(request.getStatus());

        task.setTaskList(taskList);
        task.setPosition(request.getPosition());
        task.setStatus(status);
        task.setUpdatedAt(LocalDateTime.now());

        if (status == TaskStatus.DONE && task.getCompletedAt() == null) {
            task.setCompletedAt(LocalDateTime.now());
        }

        if (status != TaskStatus.DONE) {
            task.setCompletedAt(null);
        }

        Task updatedTask = taskRepository.save(task);
        return mapToResponse(updatedTask);
    }

    @Transactional
    public String deleteTask(Long id) {
        Task task = findTaskEntityById(id);
        validateCanDeleteTask(task.getBoard());

        taskAttachmentRepository.findByTask_IdOrderByUploadedAtDesc(id)
                .forEach(attachment -> {
                    try {
                        Files.deleteIfExists(Paths.get(attachment.getFilePath()));
                    } catch (Exception ignored) {
                    }
                });

        taskAttachmentRepository.deleteByTask_Id(id);
        taskCommentRepository.deleteByTask_Id(id);

        taskRepository.delete(task);

        return "Delete task successfully";
    }

    private Task findTaskEntityById(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found with id: " + id));
    }

    private TaskPriority parsePriority(String priority) {
        if (priority == null || priority.isBlank()) {
            return TaskPriority.MEDIUM;
        }

        try {
            return TaskPriority.valueOf(priority.toUpperCase());
        } catch (Exception ex) {
            throw new RuntimeException("Priority must be LOW, MEDIUM or HIGH");
        }
    }

    private TaskStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return TaskStatus.TODO;
        }

        try {
            return TaskStatus.valueOf(status.toUpperCase());
        } catch (Exception ex) {
            throw new RuntimeException("Status must be TODO, IN_PROGRESS, REVIEW or DONE");
        }
    }

    private LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return LocalDateTime.parse(value);
        } catch (Exception ex) {
            try {
                return LocalDateTime.parse(value + "T00:00");
            } catch (Exception ex2) {
                throw new RuntimeException("Date time must be in format yyyy-MM-ddTHH:mm");
            }
        }
    }

    private void validateDates(LocalDateTime startDate, LocalDateTime dueDate) {
        if (startDate != null && dueDate != null && dueDate.isBefore(startDate)) {
            throw new RuntimeException("Due date must be greater than or equal to start date");
        }
    }

    private TaskResponse mapToResponse(Task task) {
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        DateTimeFormatter inputDateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

        return TaskResponse.builder()
                .id(task.getId())
                .taskListId(task.getTaskList().getId())
                .taskListName(task.getTaskList().getName())
                .boardId(task.getBoard().getId())
                .boardName(task.getBoard().getName())
                .title(task.getTitle())
                .description(task.getDescription())
                .priority(task.getPriority().name())
                .status(task.getStatus().name())
                .startDate(task.getStartDate() != null ? task.getStartDate().format(inputDateTimeFormatter) : null)
                .dueDate(task.getDueDate() != null ? task.getDueDate().format(inputDateTimeFormatter) : null)
                .position(task.getPosition())
                .createdById(task.getCreatedBy().getId())
                .createdByUsername(task.getCreatedBy().getUsername())
                .assignedToId(task.getAssignedTo() != null ? task.getAssignedTo().getId() : null)
                .assignedToUsername(task.getAssignedTo() != null ? task.getAssignedTo().getUsername() : null)
                .isAiGenerated(task.getIsAiGenerated())
                .completedAt(task.getCompletedAt() != null ? task.getCompletedAt().format(dateTimeFormatter) : null)
                .createdAt(task.getCreatedAt().format(dateTimeFormatter))
                .updatedAt(task.getUpdatedAt().format(dateTimeFormatter))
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

        throw new RuntimeException("You do not have permission to view tasks in this board");
    }

    private void validateCanWorkWithTasks(Board board) {
        User currentUser = getCurrentUser();

        if (hasRole(currentUser, "ADMIN")) return;
        if (isBoardOwner(board, currentUser)) return;
        if (isBoardMember(board, currentUser)) return;

        throw new RuntimeException("You do not have permission to work with tasks in this board");
    }

    private void validateCanMoveTask(Task task) {
        User currentUser = getCurrentUser();
        Board board = task.getBoard();

        if (hasRole(currentUser, "ADMIN")) return;

        if (isBoardOwner(board, currentUser)) return;

        if (
                task.getAssignedTo() != null &&
                        task.getAssignedTo().getId().equals(currentUser.getId())
        ) {
            return;
        }

        throw new RuntimeException("Only board owner or assigned user can move this task");
    }

    private void validateCanDeleteTask(Board board) {
        User currentUser = getCurrentUser();

        if (hasRole(currentUser, "ADMIN")) return;
        if (isBoardOwner(board, currentUser)) return;

        throw new RuntimeException("You do not have permission to delete tasks in this board");
    }

    private List<Long> getAccessibleBoardIds(User currentUser) {
        List<Long> ownedBoardIds = boardRepository.findByOwner_Id(currentUser.getId())
                .stream()
                .map(Board::getId)
                .toList();

        List<Long> memberBoardIds = boardMemberRepository.findByUser_Id(currentUser.getId())
                .stream()
                .map(BoardMember::getBoard)
                .map(Board::getId)
                .toList();

        return Stream.concat(ownedBoardIds.stream(), memberBoardIds.stream())
                .distinct()
                .toList();
    }
}