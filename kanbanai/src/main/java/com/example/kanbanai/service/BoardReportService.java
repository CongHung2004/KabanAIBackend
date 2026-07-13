package com.example.kanbanai.service;

import com.example.kanbanai.dto.BoardReportResponse;
import com.example.kanbanai.dto.MemberPerformanceResponse;
import com.example.kanbanai.entity.Board;
import com.example.kanbanai.entity.BoardMember;
import com.example.kanbanai.entity.Role;
import com.example.kanbanai.entity.Task;
import com.example.kanbanai.entity.TaskStatus;
import com.example.kanbanai.entity.User;
import com.example.kanbanai.repository.BoardMemberRepository;
import com.example.kanbanai.repository.BoardRepository;
import com.example.kanbanai.repository.TaskRepository;
import com.example.kanbanai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class BoardReportService {

    private final BoardRepository boardRepository;
    private final TaskRepository taskRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final UserRepository userRepository;

    public BoardReportResponse getBoardReport(Long boardId) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new RuntimeException("Board not found with id: " + boardId));

        validateCanViewReport(board);

        List<Task> tasks = taskRepository.findByBoard_IdOrderByPositionAsc(boardId);

        long totalTasks = tasks.size();
        long todoTasks = countByStatus(tasks, TaskStatus.TODO);
        long inProgressTasks = countByStatus(tasks, TaskStatus.IN_PROGRESS);
        long reviewTasks = countByStatus(tasks, TaskStatus.REVIEW);
        long doneTasks = countByStatus(tasks, TaskStatus.DONE);
        long overdueTasks = countOverdueTasks(tasks);
        long onTimeTasks = countOnTimeTasks(tasks);
        long lateTasks = countLateTasks(tasks);

        double completionRate = calculateRate(doneTasks, totalTasks);
        boolean completed = totalTasks > 0 && doneTasks == totalTasks;

        List<User> members = getBoardUsers(board);

        List<MemberPerformanceResponse> memberReports = members.stream()
                .map(member -> buildMemberReport(member, tasks))
                .sorted(Comparator.comparing(MemberPerformanceResponse::getCompletionRate).reversed())
                .toList();

        String summary = completed
                ? "Board đã hoàn thành 100%. Báo cáo có thể dùng để tham khảo hiệu suất làm việc của từng thành viên."
                : "Board chưa hoàn thành toàn bộ. Báo cáo hiện tại dùng để theo dõi tiến độ và hiệu suất tạm thời.";

        return BoardReportResponse.builder()
                .boardId(board.getId())
                .boardName(board.getName())
                .totalTasks(totalTasks)
                .todoTasks(todoTasks)
                .inProgressTasks(inProgressTasks)
                .reviewTasks(reviewTasks)
                .doneTasks(doneTasks)
                .overdueTasks(overdueTasks)
                .onTimeTasks(onTimeTasks)
                .lateTasks(lateTasks)
                .completionRate(completionRate)
                .completed(completed)
                .summary(summary)
                .memberReports(memberReports)
                .build();
    }

    private MemberPerformanceResponse buildMemberReport(User member, List<Task> boardTasks) {
        List<Task> assignedTasks = boardTasks.stream()
                .filter(task -> task.getAssignedTo() != null)
                .filter(task -> task.getAssignedTo().getId().equals(member.getId()))
                .toList();

        long totalAssigned = assignedTasks.size();
        long doneTasks = countByStatus(assignedTasks, TaskStatus.DONE);
        long todoTasks = countByStatus(assignedTasks, TaskStatus.TODO);
        long inProgressTasks = countByStatus(assignedTasks, TaskStatus.IN_PROGRESS);
        long reviewTasks = countByStatus(assignedTasks, TaskStatus.REVIEW);
        long overdueTasks = countOverdueTasks(assignedTasks);
        long onTimeTasks = countOnTimeTasks(assignedTasks);
        long lateTasks = countLateTasks(assignedTasks);

        double completionRate = calculateRate(doneTasks, totalAssigned);

        return MemberPerformanceResponse.builder()
                .userId(member.getId())
                .username(member.getUsername())
                .fullName(member.getFullName())
                .email(member.getEmail())
                .assignedTasks(totalAssigned)
                .doneTasks(doneTasks)
                .todoTasks(todoTasks)
                .inProgressTasks(inProgressTasks)
                .reviewTasks(reviewTasks)
                .overdueTasks(overdueTasks)
                .onTimeTasks(onTimeTasks)
                .lateTasks(lateTasks)
                .completionRate(completionRate)
                .performanceLabel(getPerformanceLabel(totalAssigned, completionRate, lateTasks, overdueTasks))
                .build();
    }

    private List<User> getBoardUsers(Board board) {
        List<User> members = boardMemberRepository.findByBoard_Id(board.getId())
                .stream()
                .map(BoardMember::getUser)
                .filter(Objects::nonNull)
                .toList();

        return Stream.concat(Stream.of(board.getOwner()), members.stream())
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private long countByStatus(List<Task> tasks, TaskStatus status) {
        return tasks.stream()
                .filter(task -> task.getStatus() == status)
                .count();
    }

    private long countOverdueTasks(List<Task> tasks) {
        LocalDateTime now = LocalDateTime.now();

        return tasks.stream()
                .filter(task -> task.getDueDate() != null)
                .filter(task -> task.getStatus() != TaskStatus.DONE)
                .filter(task -> task.getDueDate().isBefore(now))
                .count();
    }

    private long countOnTimeTasks(List<Task> tasks) {
        return tasks.stream()
                .filter(task -> task.getStatus() == TaskStatus.DONE)
                .filter(task -> task.getCompletedAt() != null)
                .filter(task -> task.getDueDate() != null)
                .filter(task -> !task.getCompletedAt().isAfter(task.getDueDate()))
                .count();
    }

    private long countLateTasks(List<Task> tasks) {
        return tasks.stream()
                .filter(task -> task.getStatus() == TaskStatus.DONE)
                .filter(task -> task.getCompletedAt() != null)
                .filter(task -> task.getDueDate() != null)
                .filter(task -> task.getCompletedAt().isAfter(task.getDueDate()))
                .count();
    }

    private double calculateRate(long done, long total) {
        if (total == 0) {
            return 0.0;
        }

        return Math.round((done * 10000.0) / total) / 100.0;
    }

    private String getPerformanceLabel(long totalAssigned, double completionRate, long lateTasks, long overdueTasks) {
        if (totalAssigned == 0) {
            return "Chưa có dữ liệu";
        }

        if (completionRate >= 90 && lateTasks == 0 && overdueTasks == 0) {
            return "Rất tốt";
        }

        if (completionRate >= 70 && overdueTasks <= 1) {
            return "Tốt";
        }

        if (completionRate >= 50) {
            return "Trung bình";
        }

        return "Cần cải thiện";
    }

    private void validateCanViewReport(Board board) {
        User currentUser = getCurrentUser();

        if (hasRole(currentUser, "ADMIN")) {
            return;
        }

        if (board.getOwner().getId().equals(currentUser.getId())) {
            return;
        }

        if (boardMemberRepository.existsByBoard_IdAndUser_Id(board.getId(), currentUser.getId())) {
            return;
        }

        throw new RuntimeException("You do not have permission to view this report");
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
}