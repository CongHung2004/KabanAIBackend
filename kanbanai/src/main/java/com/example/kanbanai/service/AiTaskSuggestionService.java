package com.example.kanbanai.service;

import com.example.kanbanai.dto.AiSuggestedTaskResponse;
import com.example.kanbanai.dto.AiTaskSuggestionRequest;
import com.example.kanbanai.dto.AiTaskSuggestionResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiTaskSuggestionService {

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public AiTaskSuggestionResponse generateTaskSuggestions(AiTaskSuggestionRequest request) {
        validateRequest(request);

        String goal = request.getGoal().trim();
        String prompt = buildPrompt(goal);

        String aiText = callGemini(prompt);

        List<AiSuggestedTaskResponse> suggestions = parseAiResponse(aiText);
        suggestions = normalizeSuggestions(suggestions);

        if (suggestions.isEmpty()) {
            throw new RuntimeException("AI chưa tạo được danh sách task hợp lệ.");
        }

        return new AiTaskSuggestionResponse(suggestions);
    }

    private void validateRequest(AiTaskSuggestionRequest request) {
        if (request == null) {
            throw new RuntimeException("Request không hợp lệ.");
        }

        if (request.getGoal() == null || request.getGoal().isBlank()) {
            throw new RuntimeException("Vui lòng nhập mô tả mục tiêu cho AI.");
        }
    }

    private String buildPrompt(String goal) {
        return """
                Bạn là trợ lý AI cho hệ thống quản lý công việc Kanban.

                Hãy phân tích mục tiêu dự án bên dưới và tự đề xuất danh sách task phù hợp để đưa vào Kanban.

                Mục tiêu dự án:
                "%s"

                Quy tắc bắt buộc:
                - Tự quyết định số lượng task phù hợp với độ phức tạp của dự án.
                - Nên tạo từ 4 đến 8 task.
                - Không tạo quá 8 task.
                - Nếu dự án đơn giản, tạo ít task hơn.
                - Nếu dự án nhiều chức năng, tạo nhiều task hơn.
                - Ngôn ngữ: tiếng Việt.
                - Task phải ngắn gọn, rõ ràng, phù hợp để demo đồ án tốt nghiệp.
                - Mỗi task bắt buộc có đủ 4 trường: title, description, priority, status.
                - title: tên task ngắn gọn.
                - description: mô tả rõ việc cần làm, không quá dài.
                - priority tự chọn theo mức độ quan trọng, chỉ được là LOW, MEDIUM hoặc HIGH.
                - status luôn là TODO.
                - Không dùng markdown.
                - Không bọc JSON trong ```json.
                - Không giải thích thêm.
                - Không thêm chữ trước hoặc sau JSON.
                - Chỉ trả về JSON array hợp lệ.

                Định dạng trả về chính xác:
                [
                  {
                    "title": "Tên task",
                    "description": "Mô tả task",
                    "priority": "MEDIUM",
                    "status": "TODO"
                  }
                ]
                """.formatted(goal);
    }

    private String callGemini(String prompt) {
        try {
            RestTemplate restTemplate = new RestTemplate();

            Map<String, Object> textPart = new HashMap<>();
            textPart.put("text", prompt);

            Map<String, Object> content = new HashMap<>();
            content.put("parts", List.of(textPart));

            Map<String, Object> generationConfig = new HashMap<>();
            generationConfig.put("temperature", 0.3);
            generationConfig.put("maxOutputTokens", 3000);
            generationConfig.put("responseMimeType", "application/json");

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("contents", List.of(content));
            requestBody.put("generationConfig", generationConfig);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-goog-api-key", geminiApiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                    geminiApiUrl,
                    HttpMethod.POST,
                    entity,
                    Map.class
            );

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new RuntimeException("Không nhận được phản hồi hợp lệ từ Gemini.");
            }

            return extractTextFromGeminiResponse(response.getBody());

        } catch (HttpStatusCodeException e) {
            String responseBody = e.getResponseBodyAsString();
            int statusCode = e.getStatusCode().value();

            if (statusCode == 400) {
                throw new RuntimeException("Request gửi tới Gemini không hợp lệ. Hãy kiểm tra gemini.api.url, model hoặc responseMimeType.");
            }

            if (statusCode == 401 || statusCode == 403) {
                throw new RuntimeException("Gemini API key không hợp lệ hoặc chưa có quyền sử dụng.");
            }

            if (statusCode == 429) {
                throw new RuntimeException("Gemini API đang bị giới hạn lượt gọi. Vui lòng thử lại sau.");
            }

            if (statusCode == 503) {
                throw new RuntimeException("Gemini đang quá tải hoặc tạm thời không khả dụng. Vui lòng thử lại sau.");
            }

            throw new RuntimeException("Không thể gọi Gemini API: " + responseBody);

        } catch (Exception e) {
            throw new RuntimeException("Không thể gọi Gemini API: " + e.getMessage());
        }
    }

    private String extractTextFromGeminiResponse(Map responseBody) {
        try {
            List candidates = (List) responseBody.get("candidates");

            if (candidates == null || candidates.isEmpty()) {
                throw new RuntimeException("Gemini không trả về candidates.");
            }

            Map firstCandidate = (Map) candidates.get(0);

            Object finishReason = firstCandidate.get("finishReason");
            if (finishReason != null && "MAX_TOKENS".equalsIgnoreCase(String.valueOf(finishReason))) {
                throw new RuntimeException("Gemini trả về quá dài và bị cắt. Vui lòng thử lại hoặc rút gọn mô tả dự án.");
            }

            Map content = (Map) firstCandidate.get("content");

            if (content == null) {
                throw new RuntimeException("Gemini response không có content.");
            }

            List parts = (List) content.get("parts");

            if (parts == null || parts.isEmpty()) {
                throw new RuntimeException("Gemini không trả về nội dung.");
            }

            Map firstPart = (Map) parts.get(0);
            Object text = firstPart.get("text");

            if (text == null || String.valueOf(text).isBlank()) {
                throw new RuntimeException("Gemini response không có text.");
            }

            return String.valueOf(text);

        } catch (Exception e) {
            throw new RuntimeException("Không thể đọc phản hồi Gemini: " + e.getMessage());
        }
    }

    private List<AiSuggestedTaskResponse> parseAiResponse(String aiText) {
        try {
            String cleanedJson = cleanJson(aiText);

            if (cleanedJson.startsWith("[")) {
                return objectMapper.readValue(
                        cleanedJson,
                        new TypeReference<List<AiSuggestedTaskResponse>>() {}
                );
            }

            if (cleanedJson.startsWith("{")) {
                JsonNode root = objectMapper.readTree(cleanedJson);

                if (root.has("suggestions") && root.get("suggestions").isArray()) {
                    return objectMapper.readValue(
                            root.get("suggestions").toString(),
                            new TypeReference<List<AiSuggestedTaskResponse>>() {}
                    );
                }

                if (root.has("tasks") && root.get("tasks").isArray()) {
                    return objectMapper.readValue(
                            root.get("tasks").toString(),
                            new TypeReference<List<AiSuggestedTaskResponse>>() {}
                    );
                }

                if (root.has("data") && root.get("data").isArray()) {
                    return objectMapper.readValue(
                            root.get("data").toString(),
                            new TypeReference<List<AiSuggestedTaskResponse>>() {}
                    );
                }

                if (
                        root.has("data")
                                && root.get("data").has("tasks")
                                && root.get("data").get("tasks").isArray()
                ) {
                    return objectMapper.readValue(
                            root.get("data").get("tasks").toString(),
                            new TypeReference<List<AiSuggestedTaskResponse>>() {}
                    );
                }
            }

            throw new RuntimeException("Không tìm thấy JSON array task.");

        } catch (Exception e) {
            throw new RuntimeException("AI trả về dữ liệu không đúng định dạng JSON. Vui lòng bấm gợi ý lại.");
        }
    }

    private String cleanJson(String text) {
        if (text == null || text.isBlank()) {
            return "[]";
        }

        String cleaned = text.trim();

        cleaned = cleaned
                .replace("```json", "")
                .replace("```JSON", "")
                .replace("```", "")
                .trim();

        int arrayStart = cleaned.indexOf("[");
        int arrayEnd = cleaned.lastIndexOf("]");

        if (arrayStart >= 0 && arrayEnd >= 0 && arrayEnd > arrayStart) {
            return cleaned.substring(arrayStart, arrayEnd + 1).trim();
        }

        int objectStart = cleaned.indexOf("{");
        int objectEnd = cleaned.lastIndexOf("}");

        if (objectStart >= 0 && objectEnd >= 0 && objectEnd > objectStart) {
            return cleaned.substring(objectStart, objectEnd + 1).trim();
        }

        return cleaned;
    }

    private List<AiSuggestedTaskResponse> normalizeSuggestions(List<AiSuggestedTaskResponse> suggestions) {
        List<AiSuggestedTaskResponse> result = new ArrayList<>();

        if (suggestions == null) {
            return result;
        }

        for (AiSuggestedTaskResponse item : suggestions) {
            if (item == null) {
                continue;
            }

            String title = normalizeText(item.getTitle());
            String description = normalizeText(item.getDescription());
            String priority = normalizePriority(item.getPriority());
            String status = "TODO";

            if (title.isBlank()) {
                continue;
            }

            if (description.isBlank()) {
                description = "Thực hiện công việc: " + title;
            }

            AiSuggestedTaskResponse normalized = new AiSuggestedTaskResponse();
            normalized.setTitle(title);
            normalized.setDescription(description);
            normalized.setPriority(priority);
            normalized.setStatus(status);

            result.add(normalized);

            /*
             * Chặn tối đa 8 task để tránh UI quá dài và tránh Gemini trả dữ liệu quá lớn.
             * AI vẫn được tự quyết định số lượng trong khoảng hợp lý.
             */
            if (result.size() >= 8) {
                break;
            }
        }

        return result;
    }

    private String normalizeText(String value) {
        if (value == null) {
            return "";
        }

        return value.trim();
    }

    private String normalizePriority(String priority) {
        if (priority == null) {
            return "MEDIUM";
        }

        String value = priority.trim().toUpperCase();

        if (value.equals("LOW") || value.equals("MEDIUM") || value.equals("HIGH")) {
            return value;
        }

        return "MEDIUM";
    }
}