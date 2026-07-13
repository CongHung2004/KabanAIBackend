package com.example.kanbanai.service;

import com.example.kanbanai.dto.CreateTaskListRequest;
import com.example.kanbanai.dto.TaskListResponse;
import com.example.kanbanai.dto.UpdateTaskListRequest;
import com.example.kanbanai.entity.Board;
import com.example.kanbanai.entity.BoardMember;
import com.example.kanbanai.entity.Role;
import com.example.kanbanai.entity.TaskList;
import com.example.kanbanai.entity.User;
import com.example.kanbanai.repository.BoardMemberRepository;
import com.example.kanbanai.repository.BoardRepository;
import com.example.kanbanai.repository.TaskCommentRepository;
import com.example.kanbanai.repository.TaskListRepository;
import com.example.kanbanai.repository.TaskRepository;
import com.example.kanbanai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class TaskListService {

    private final TaskListRepository taskListRepository;
    private final BoardRepository boardRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final TaskCommentRepository taskCommentRepository;

    public List<TaskListResponse> getAllTaskLists() {
        User currentUser = getCurrentUser();

        if (hasRole(currentUser, "ADMIN")) {
            return taskListRepository.findAll()
                    .stream()
                    .map(this::mapToResponse)
                    .toList();
        }

        List<Long> accessibleBoardIds = getAccessibleBoardIds(currentUser);

        return taskListRepository.findAll()
                .stream()
                .filter(taskList -> accessibleBoardIds.contains(taskList.getBoard().getId()))
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public List<TaskListResponse> getTaskListsByBoardId(Long boardId) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new RuntimeException("Board not found with id: " + boardId));

        validateCanViewBoard(board);

        ensureDefaultTaskLists(board);

        return taskListRepository.findByBoard_IdOrderByPositionAsc(board.getId())
                .stream()
                .sorted(Comparator.comparing(TaskList::getPosition))
                .map(this::mapToResponse)
                .toList();
    }

    public TaskListResponse getTaskListById(Long id) {
        TaskList taskList = findTaskListEntityById(id);
        validateCanViewBoard(taskList.getBoard());
        return mapToResponse(taskList);
    }

    public TaskListResponse createTaskList(CreateTaskListRequest request) {
        throw new RuntimeException("Task lists are fixed and cannot be created manually");
    }

    public TaskListResponse updateTaskList(Long id, UpdateTaskListRequest request) {
        throw new RuntimeException("Task lists are fixed and cannot be updated manually");
    }

    @Transactional
    public String deleteTaskList(Long id) {
        throw new RuntimeException("Task lists are fixed and cannot be deleted manually");
    }

    private void ensureDefaultTaskLists(Board board) {
        List<TaskList> currentLists = taskListRepository.findByBoard_IdOrderByPositionAsc(board.getId());

        createMissingDefaultList(board, currentLists, "To Do", 0, "#8EDAF2");
        createMissingDefaultList(board, currentLists, "In Progress", 1, "#5BC0EB");
        createMissingDefaultList(board, currentLists, "Review", 2, "#FBBF24");
        createMissingDefaultList(board, currentLists, "Done", 3, "#22C55E");
    }

    private void createMissingDefaultList(
            Board board,
            List<TaskList> currentLists,
            String name,
            Integer position,
            String colorCode
    ) {
        boolean exists = currentLists.stream()
                .anyMatch(taskList -> taskList.getName() != null && taskList.getName().equalsIgnoreCase(name));

        if (exists) {
            return;
        }

        TaskList taskList = TaskList.builder()
                .board(board)
                .name(name)
                .position(position)
                .colorCode(colorCode)
                .createdAt(LocalDateTime.now())
                .build();

        taskListRepository.save(taskList);
    }

    private TaskList findTaskListEntityById(Long id) {
        return taskListRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task list not found with id: " + id));
    }

    private TaskListResponse mapToResponse(TaskList taskList) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        return TaskListResponse.builder()
                .id(taskList.getId())
                .boardId(taskList.getBoard().getId())
                .boardName(taskList.getBoard().getName())
                .name(taskList.getName())
                .position(taskList.getPosition())
                .colorCode(taskList.getColorCode())
                .createdAt(taskList.getCreatedAt().format(formatter))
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

        if (hasRole(currentUser, "ADMIN")) {
            return;
        }

        if (isBoardOwner(board, currentUser)) {
            return;
        }

        if (isBoardMember(board, currentUser)) {
            return;
        }

        throw new RuntimeException("You do not have permission to view this board");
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