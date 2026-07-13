package com.example.kanbanai.service;

import com.example.kanbanai.dto.AiBoardChatRequest;
import com.example.kanbanai.dto.AiBoardChatResponse;
import com.example.kanbanai.dto.BoardMemberResponse;
import com.example.kanbanai.dto.BoardResponse;
import com.example.kanbanai.dto.TaskListResponse;
import com.example.kanbanai.dto.TaskResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiBoardAssistantService {

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final BoardService boardService;
    private final TaskService taskService;
    private final TaskListService taskListService;
    private final BoardMemberService boardMemberService;

    public AiBoardAssistantService(
            BoardService boardService,
            TaskService taskService,
            TaskListService taskListService,
            BoardMemberService boardMemberService
    ) {
        this.boardService = boardService;
        this.taskService = taskService;
        this.taskListService = taskListService;
        this.boardMemberService = boardMemberService;
    }

    public AiBoardChatResponse chat(Long boardId, AiBoardChatRequest request) {
        validateRequest(boardId, request);

        BoardResponse board = boardService.getBoardById(boardId);
        List<TaskListResponse> lists = taskListService.getTaskListsByBoardId(boardId);
        List<TaskResponse> tasks = taskService.getTasksByBoardId(boardId);
        List<BoardMemberResponse> members = boardMemberService.getMembersByBoardId(boardId);

        String boardContext = buildBoardContext(board, lists, tasks, members);
        String prompt = buildPrompt(boardContext, request.getMessage().trim());

        String reply = callGemini(prompt);

        return new AiBoardChatResponse(reply);
    }

    private void validateRequest(Long boardId, AiBoardChatRequest request) {
        if (boardId == null) {
            throw new RuntimeException("Không tìm thấy boardId.");
        }

        if (request == null || request.getMessage() == null || request.getMessage().isBlank()) {
            throw new RuntimeException("Vui lòng nhập nội dung cần hỏi AI.");
        }
    }

    private String buildBoardContext(
            BoardResponse board,
            List<TaskListResponse> lists,
            List<TaskResponse> tasks,
            List<BoardMemberResponse> members
    ) {
        StringBuilder sb = new StringBuilder();

        sb.append("THÔNG TIN BOARD\n");
        sb.append("Board ID: ").append(safe(board.getId())).append("\n");
        sb.append("Tên board: ").append(safe(board.getName())).append("\n");
        sb.append("Mô tả board: ").append(safe(board.getDescription())).append("\n");
        sb.append("Visibility: ").append(safe(board.getVisibility())).append("\n");
        sb.append("Owner username: ").append(safe(board.getOwnerUsername())).append("\n");
        sb.append("Owner full name: ").append(safe(board.getOwnerFullName())).append("\n\n");

        sb.append("DANH SÁCH THÀNH VIÊN\n");
        if (members == null || members.isEmpty()) {
            sb.append("- Chưa có thành viên nào ngoài chủ board hoặc chưa có dữ liệu thành viên.\n");
        } else {
            for (BoardMemberResponse member : members) {
                sb.append("- UserId: ").append(safe(member.getUserId())).append("\n");
                sb.append("  Username: ").append(safe(member.getUsername())).append("\n");
                sb.append("  FullName: ").append(safe(member.getFullName())).append("\n");
                sb.append("  Email: ").append(safe(member.getEmail())).append("\n");
                sb.append("  MemberRole: ").append(safe(member.getMemberRole())).append("\n");
                sb.append("  JoinedAt: ").append(safe(member.getJoinedAt())).append("\n\n");
            }
        }

        sb.append("DANH SÁCH CỘT / LIST\n");
        if (lists == null || lists.isEmpty()) {
            sb.append("- Board chưa có danh sách công việc.\n");
        } else {
            for (TaskListResponse list : lists) {
                sb.append("- ListId: ").append(safe(list.getId())).append("\n");
                sb.append("  Name: ").append(safe(list.getName())).append("\n");
                sb.append("  Position: ").append(safe(list.getPosition())).append("\n");
                sb.append("  ColorCode: ").append(safe(list.getColorCode())).append("\n\n");
            }
        }

        sb.append("DANH SÁCH TASK\n");
        if (tasks == null || tasks.isEmpty()) {
            sb.append("- Board chưa có task.\n");
        } else {
            for (TaskResponse task : tasks) {
                sb.append("- TaskId: ").append(safe(task.getId())).append("\n");
                sb.append("  Title: ").append(safe(task.getTitle())).append("\n");
                sb.append("  Description: ").append(safe(task.getDescription())).append("\n");
                sb.append("  TaskListId: ").append(safe(task.getTaskListId())).append("\n");
                sb.append("  TaskListName: ").append(safe(task.getTaskListName())).append("\n");
                sb.append("  Status: ").append(safe(task.getStatus())).append("\n");
                sb.append("  Priority: ").append(safe(task.getPriority())).append("\n");
                sb.append("  StartDate: ").append(safe(task.getStartDate())).append("\n");
                sb.append("  DueDate: ").append(safe(task.getDueDate())).append("\n");
                sb.append("  Position: ").append(safe(task.getPosition())).append("\n");
                sb.append("  CreatedById: ").append(safe(task.getCreatedById())).append("\n");
                sb.append("  CreatedByUsername: ").append(safe(task.getCreatedByUsername())).append("\n");
                sb.append("  AssignedToId: ").append(safe(task.getAssignedToId())).append("\n");
                sb.append("  AssignedToUsername: ").append(safe(task.getAssignedToUsername())).append("\n");
                sb.append("  IsAiGenerated: ").append(safe(task.getIsAiGenerated())).append("\n");
                sb.append("  CompletedAt: ").append(safe(task.getCompletedAt())).append("\n");
                sb.append("  CreatedAt: ").append(safe(task.getCreatedAt())).append("\n");
                sb.append("  UpdatedAt: ").append(safe(task.getUpdatedAt())).append("\n\n");
            }
        }

        return sb.toString();
    }

    private String buildPrompt(String boardContext, String userMessage) {
        return """
                Bạn là trợ lý AI trong hệ thống quản lý công việc Kanban.

                Bạn đang hỗ trợ người dùng trong một board cụ thể.
                Hãy chỉ dựa trên dữ liệu board được cung cấp để trả lời.
                Nếu dữ liệu không đủ, hãy nói rõ là chưa đủ dữ liệu.
                Không bịa thông tin ngoài dữ liệu board.

                Bạn có thể hỗ trợ:
                - Phân tích tiến độ board.
                - Tóm tắt tình trạng công việc.
                - Phát hiện task quá hạn hoặc sắp đến hạn.
                - Gợi ý task nên ưu tiên.
                - Gợi ý thêm task mới phù hợp với board.
                - Phân tích khối lượng công việc của thành viên.
                - Nhận xét hiệu suất dựa trên task, nhưng phải khách quan, lịch sự, không phán xét cá nhân.
                - Chia nhỏ task lớn nếu người dùng yêu cầu.
                - Cải thiện mô tả task nếu người dùng yêu cầu.

                Quy tắc trả lời:
                - Trả lời bằng tiếng Việt.
                - Ngắn gọn, rõ ràng, dễ hiểu.
                - Có thể dùng gạch đầu dòng.
                - Khi phân tích thành viên, chỉ đánh giá dựa trên số lượng task, trạng thái task, deadline và priority.
                - Không kết luận tiêu cực về con người, chỉ nói về tình trạng công việc.
                - Không dùng markdown phức tạp.
                - Không trả về JSON, trừ khi người dùng yêu cầu tạo task dạng JSON.

                DỮ LIỆU BOARD:
                %s

                CÂU HỎI / YÊU CẦU CỦA NGƯỜI DÙNG:
                "%s"
                """.formatted(boardContext, userMessage);
    }

    private String callGemini(String prompt) {
        try {
            RestTemplate restTemplate = new RestTemplate();

            Map<String, Object> textPart = new HashMap<>();
            textPart.put("text", prompt);

            Map<String, Object> content = new HashMap<>();
            content.put("parts", List.of(textPart));

            Map<String, Object> generationConfig = new HashMap<>();
            generationConfig.put("temperature", 0.4);
            generationConfig.put("maxOutputTokens", 2200);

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
            int statusCode = e.getStatusCode().value();

            if (statusCode == 400) {
                throw new RuntimeException("Request gửi tới Gemini không hợp lệ. Hãy kiểm tra gemini.api.url hoặc model.");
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

            throw new RuntimeException("Không thể gọi Gemini API: " + e.getResponseBodyAsString());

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
                throw new RuntimeException("Gemini trả lời quá dài và bị cắt. Vui lòng hỏi ngắn hơn hoặc giảm số lượng task trong board.");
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

            return String.valueOf(text).trim();

        } catch (Exception e) {
            throw new RuntimeException("Không thể đọc phản hồi Gemini: " + e.getMessage());
        }
    }

    private String safe(Object value) {
        if (value == null) {
            return "--";
        }

        String text = String.valueOf(value).trim();

        if (text.isBlank()) {
            return "--";
        }

        return text;
    }
}