package com.example.kanbanai.controller;

import com.example.kanbanai.dto.BoardReportResponse;
import com.example.kanbanai.service.BoardReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class BoardReportController {

    private final BoardReportService boardReportService;

    @GetMapping("/boards/{boardId}")
    public BoardReportResponse getBoardReport(@PathVariable Long boardId) {
        return boardReportService.getBoardReport(boardId);
    }
}