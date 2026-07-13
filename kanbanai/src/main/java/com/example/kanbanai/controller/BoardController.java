package com.example.kanbanai.controller;

import com.example.kanbanai.dto.BoardResponse;
import com.example.kanbanai.dto.CreateBoardRequest;
import com.example.kanbanai.dto.UpdateBoardRequest;
import com.example.kanbanai.service.BoardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/boards")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;

    @GetMapping
    public List<BoardResponse> getAllBoards() {
        return boardService.getAllBoards();
    }

    @GetMapping("/{id}")
    public BoardResponse getBoardById(@PathVariable Long id) {
        return boardService.getBoardById(id);
    }

    @GetMapping("/owner/{ownerId}")
    public List<BoardResponse> getBoardsByOwner(@PathVariable Long ownerId) {
        return boardService.getBoardsByOwner(ownerId);
    }

    @PostMapping
    public BoardResponse createBoard(@Valid @RequestBody CreateBoardRequest request) {
        return boardService.createBoard(request);
    }

    @PutMapping("/{id}")
    public BoardResponse updateBoard(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBoardRequest request
    ) {
        return boardService.updateBoard(id, request);
    }

    @DeleteMapping("/{id}")
    public String deleteBoard(@PathVariable Long id) {
        boardService.deleteBoard(id);
        return "Delete board successfully";
    }
}