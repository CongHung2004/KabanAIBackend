package com.example.kanbanai.service;

import com.example.kanbanai.dto.AddBoardMemberRequest;
import com.example.kanbanai.dto.BoardMemberResponse;
import com.example.kanbanai.entity.*;
import com.example.kanbanai.repository.BoardMemberRepository;
import com.example.kanbanai.repository.BoardRepository;
import com.example.kanbanai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BoardMemberService {

    private final BoardMemberRepository boardMemberRepository;
    private final BoardRepository boardRepository;
    private final UserRepository userRepository;

    public List<BoardMemberResponse> getAllBoardMembers() {
        User currentUser = getCurrentUser();

        if (!hasRole(currentUser, "ADMIN")) {
            throw new RuntimeException("You do not have permission to view all board members");
        }

        return boardMemberRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<BoardMemberResponse> getMembersByBoardId(Long boardId) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new RuntimeException("Board not found with id: " + boardId));

        validateCanViewBoardMembers(board);

        return boardMemberRepository.findByBoard_Id(board.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public BoardMemberResponse addMember(AddBoardMemberRequest request) {
        Board board = boardRepository.findById(request.getBoardId())
                .orElseThrow(() -> new RuntimeException("Board not found with id: " + request.getBoardId()));

        validateCanManageBoardMembers(board);

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found with email: " + request.getEmail()));

        if (boardMemberRepository.existsByBoard_IdAndUser_Id(board.getId(), user.getId())) {
            throw new RuntimeException("User is already a member of this board");
        }

        if (board.getOwner().getId().equals(user.getId())) {
            throw new RuntimeException("Board owner does not need to be added as a member");
        }

        BoardMemberRole memberRole = parseMemberRole(request.getMemberRole());

        BoardMember boardMember = BoardMember.builder()
                .id(new BoardMemberId(board.getId(), user.getId()))
                .board(board)
                .user(user)
                .memberRole(memberRole)
                .joinedAt(LocalDateTime.now())
                .build();

        BoardMember savedBoardMember = boardMemberRepository.save(boardMember);
        return mapToResponse(savedBoardMember);
    }

    @Transactional
    public String removeMember(Long boardId, Long userId) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new RuntimeException("Board not found with id: " + boardId));

        validateCanManageBoardMembers(board);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        if (!boardMemberRepository.existsByBoard_IdAndUser_Id(board.getId(), user.getId())) {
            throw new RuntimeException("User is not a member of this board");
        }

        boardMemberRepository.deleteByBoard_IdAndUser_Id(boardId, userId);

        return "Remove member successfully";
    }

    private BoardMemberRole parseMemberRole(String role) {
        if (role == null || role.isBlank()) {
            return BoardMemberRole.MEMBER;
        }

        try {
            return BoardMemberRole.valueOf(role.toUpperCase());
        } catch (Exception ex) {
            throw new RuntimeException("Member role must be ADMIN or MEMBER");
        }
    }

    private BoardMemberResponse mapToResponse(BoardMember boardMember) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        return BoardMemberResponse.builder()
                .boardId(boardMember.getBoard().getId())
                .userId(boardMember.getUser().getId())
                .username(boardMember.getUser().getUsername())
                .fullName(boardMember.getUser().getFullName())
                .email(boardMember.getUser().getEmail())
                .memberRole(boardMember.getMemberRole().name())
                .joinedAt(boardMember.getJoinedAt().format(formatter))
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

    private void validateCanViewBoardMembers(Board board) {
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

        throw new RuntimeException("You do not have permission to view members of this board");
    }

    private void validateCanManageBoardMembers(Board board) {
        User currentUser = getCurrentUser();

        if (hasRole(currentUser, "ADMIN")) {
            return;
        }

        if (isBoardOwner(board, currentUser)) {
            return;
        }

        throw new RuntimeException("You do not have permission to manage members of this board");
    }
}