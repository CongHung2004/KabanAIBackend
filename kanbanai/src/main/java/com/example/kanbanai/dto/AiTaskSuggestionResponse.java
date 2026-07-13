package com.example.kanbanai.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AiTaskSuggestionResponse {
    private List<AiSuggestedTaskResponse> suggestions;
}