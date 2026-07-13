package com.example.kanbanai.controller;

import com.example.kanbanai.dto.TaskAttachmentResponse;
import com.example.kanbanai.entity.TaskAttachment;
import com.example.kanbanai.service.TaskAttachmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/task-attachments")
@RequiredArgsConstructor
public class TaskAttachmentController {

    private final TaskAttachmentService taskAttachmentService;

    @PostMapping(value = "/task/{taskId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<TaskAttachmentResponse> uploadFiles(
            @PathVariable Long taskId,
            @RequestParam("files") MultipartFile[] files
    ) {
        return taskAttachmentService.uploadFiles(taskId, Arrays.asList(files));
    }

    @GetMapping("/task/{taskId}")
    public List<TaskAttachmentResponse> getAttachmentsByTask(@PathVariable Long taskId) {
        return taskAttachmentService.getAttachmentsByTask(taskId);
    }

    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<Resource> downloadFile(@PathVariable Long attachmentId) {
        TaskAttachment attachment = taskAttachmentService.getAttachmentEntity(attachmentId);
        Resource resource = taskAttachmentService.loadFileAsResource(attachmentId);

        String encodedFileName = URLEncoder.encode(
                attachment.getOriginalFileName(),
                StandardCharsets.UTF_8
        ).replaceAll("\\+", "%20");

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename*=UTF-8''" + encodedFileName
                )
                .body(resource);
    }

    @DeleteMapping("/{attachmentId}")
    public String deleteAttachment(@PathVariable Long attachmentId) {
        taskAttachmentService.deleteAttachment(attachmentId);
        return "Delete attachment successfully";
    }
}