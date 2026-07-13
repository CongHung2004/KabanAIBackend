package com.example.kanbanai.controller;

import com.example.kanbanai.dto.AddBoardMemberRequest;
import com.example.kanbanai.dto.BoardMemberResponse;
import com.example.kanbanai.service.BoardMemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/board-members")
@RequiredArgsConstructor
public class BoardMemberController {

    private final BoardMemberService boardMemberService;

    @GetMapping
    public List<BoardMemberResponse> getAllBoardMembers() {
        return boardMemberService.getAllBoardMembers();
    }

    @GetMapping("/board/{boardId}")
    public List<BoardMemberResponse> getMembersByBoardId(@PathVariable Long boardId) {
        return boardMemberService.getMembersByBoardId(boardId);
    }

    @PostMapping
    public BoardMemberResponse addMember(@Valid @RequestBody AddBoardMemberRequest request) {
        return boardMemberService.addMember(request);
    }

    @DeleteMapping
    public String removeMember(
            @RequestParam Long boardId,
            @RequestParam Long userId
    ) {
        return boardMemberService.removeMember(boardId, userId);
    }
}