package com.example.kanbanai.service;

import com.example.kanbanai.dto.BoardResponse;
import com.example.kanbanai.dto.CreateBoardRequest;
import com.example.kanbanai.dto.UpdateBoardRequest;
import com.example.kanbanai.entity.Board;
import com.example.kanbanai.entity.BoardMember;
import com.example.kanbanai.entity.BoardVisibility;
import com.example.kanbanai.entity.Role;
import com.example.kanbanai.entity.Task;
import com.example.kanbanai.entity.TaskList;
import com.example.kanbanai.entity.User;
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
public class BoardService {

    private final BoardRepository boardRepository;
    private final UserRepository userRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final TaskRepository taskRepository;
    private final TaskListRepository taskListRepository;
    private final TaskCommentRepository taskCommentRepository;
    private final TaskAttachmentRepository taskAttachmentRepository;

    public List<BoardResponse> getAllBoards() {
        User currentUser = getCurrentUser();

        if (hasRole(currentUser, "ADMIN")) {
            return boardRepository.findAll()
                    .stream()
                    .map(this::mapToResponse)
                    .toList();
        }

        List<Board> ownedBoards = boardRepository.findByOwner_Id(currentUser.getId());

        List<Board> memberBoards = boardMemberRepository.findByUser_Id(currentUser.getId())
                .stream()
                .map(BoardMember::getBoard)
                .toList();

        return Stream.concat(ownedBoards.stream(), memberBoards.stream())
                .distinct()
                .map(this::mapToResponse)
                .toList();
    }

    public List<BoardResponse> getBoardsByOwner(Long ownerId) {
        User currentUser = getCurrentUser();

        if (!hasRole(currentUser, "ADMIN") && !currentUser.getId().equals(ownerId)) {
            throw new RuntimeException("You do not have permission to view these boards");
        }

        return boardRepository.findByOwner_Id(ownerId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public BoardResponse getBoardById(Long id) {
        Board board = findBoardEntityById(id);
        validateCanViewBoard(board);
        return mapToResponse(board);
    }

    @Transactional
    public BoardResponse createBoard(CreateBoardRequest request) {
        User currentUser = getCurrentUser();

        Board board = Board.builder()
                .name(request.getName())
                .description(request.getDescription())
                .owner(currentUser)
                .visibility(parseVisibility(request.getVisibility()))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Board savedBoard = boardRepository.save(board);

        createDefaultTaskLists(savedBoard);

        return mapToResponse(savedBoard);
    }

    public BoardResponse updateBoard(Long id, UpdateBoardRequest request) {
        Board board = findBoardEntityById(id);
        validateCanManageBoard(board);

        board.setName(request.getName());
        board.setDescription(request.getDescription());
        board.setVisibility(parseVisibility(request.getVisibility()));
        board.setUpdatedAt(LocalDateTime.now());

        Board updatedBoard = boardRepository.save(board);
        return mapToResponse(updatedBoard);
    }

    @Transactional
    public void deleteBoard(Long id) {
        Board board = findBoardEntityById(id);
        validateCanManageBoard(board);

        List<Long> taskIds = taskRepository.findByBoard_IdOrderByPositionAsc(id)
                .stream()
                .map(Task::getId)
                .toList();

        if (!taskIds.isEmpty()) {
            taskAttachmentRepository.findByTask_IdIn(taskIds)
                    .forEach(attachment -> {
                        try {
                            Files.deleteIfExists(Paths.get(attachment.getFilePath()));
                        } catch (Exception ignored) {
                        }
                    });

            taskAttachmentRepository.deleteByTask_IdIn(taskIds);
            taskCommentRepository.deleteByTask_IdIn(taskIds);
        }

        taskRepository.deleteByBoard_Id(id);
        taskListRepository.deleteByBoard_Id(id);
        boardMemberRepository.deleteByBoard_Id(id);

        boardRepository.delete(board);
    }

    private void createDefaultTaskLists(Board board) {
        LocalDateTime now = LocalDateTime.now();

        List<TaskList> defaultLists = List.of(
                TaskList.builder()
                        .board(board)
                        .name("To Do")
                        .position(0)
                        .colorCode("#8EDAF2")
                        .createdAt(now)
                        .build(),

                TaskList.builder()
                        .board(board)
                        .name("In Progress")
                        .position(1)
                        .colorCode("#5BC0EB")
                        .createdAt(now)
                        .build(),

                TaskList.builder()
                        .board(board)
                        .name("Review")
                        .position(2)
                        .colorCode("#FBBF24")
                        .createdAt(now)
                        .build(),

                TaskList.builder()
                        .board(board)
                        .name("Done")
                        .position(3)
                        .colorCode("#22C55E")
                        .createdAt(now)
                        .build()
        );

        taskListRepository.saveAll(defaultLists);
    }

    private Board findBoardEntityById(Long id) {
        return boardRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Board not found with id: " + id));
    }

    private BoardVisibility parseVisibility(String visibility) {
        try {
            return BoardVisibility.valueOf(visibility.toUpperCase());
        } catch (Exception ex) {
            throw new RuntimeException("Visibility must be PRIVATE or TEAM");
        }
    }

    private BoardResponse mapToResponse(Board board) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        return BoardResponse.builder()
                .id(board.getId())
                .name(board.getName())
                .description(board.getDescription())
                .ownerId(board.getOwner().getId())
                .ownerUsername(board.getOwner().getUsername())
                .ownerFullName(board.getOwner().getFullName())
                .visibility(board.getVisibility().name())
                .createdAt(board.getCreatedAt().format(formatter))
                .updatedAt(board.getUpdatedAt().format(formatter))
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

    private void validateCanManageBoard(Board board) {
        User currentUser = getCurrentUser();

        if (hasRole(currentUser, "ADMIN")) {
            return;
        }

        if (isBoardOwner(board, currentUser)) {
            return;
        }

        throw new RuntimeException("You do not have permission to manage this board");
    }
}