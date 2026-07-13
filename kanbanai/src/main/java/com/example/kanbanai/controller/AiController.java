package com.example.kanbanai.controller;

import com.example.kanbanai.dto.AiBoardChatRequest;
import com.example.kanbanai.dto.AiBoardChatResponse;
import com.example.kanbanai.dto.AiTaskSuggestionRequest;
import com.example.kanbanai.dto.AiTaskSuggestionResponse;
import com.example.kanbanai.service.AiBoardAssistantService;
import com.example.kanbanai.service.AiTaskSuggestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiTaskSuggestionService aiTaskSuggestionService;
    private final AiBoardAssistantService aiBoardAssistantService;

    @PostMapping("/task-suggestions")
    public AiTaskSuggestionResponse generateTaskSuggestions(
            @RequestBody AiTaskSuggestionRequest request
    ) {
        return aiTaskSuggestionService.generateTaskSuggestions(request);
    }

    @PostMapping("/boards/{boardId}/chat")
    public AiBoardChatResponse chatWithBoardAi(
            @PathVariable Long boardId,
            @RequestBody AiBoardChatRequest request
    ) {
        return aiBoardAssistantService.chat(boardId, request);
    }
}