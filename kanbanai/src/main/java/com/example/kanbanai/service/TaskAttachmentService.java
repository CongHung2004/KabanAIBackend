package com.example.kanbanai.service;

import com.example.kanbanai.dto.TaskAttachmentResponse;
import com.example.kanbanai.entity.*;
import com.example.kanbanai.repository.BoardMemberRepository;
import com.example.kanbanai.repository.TaskAttachmentRepository;
import com.example.kanbanai.repository.TaskRepository;
import com.example.kanbanai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskAttachmentService {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;
    private static final int MAX_FILES_PER_UPLOAD = 5;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png",
            ".pdf",
            ".doc", ".docx",
            ".xls", ".xlsx",
            ".txt",
            ".zip", ".rar"
    );

    private final TaskAttachmentRepository taskAttachmentRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final BoardMemberRepository boardMemberRepository;

    @Value("${file.upload-dir}")
    private String uploadDir;

    @Transactional
    public List<TaskAttachmentResponse> uploadFiles(Long taskId, List<MultipartFile> files) {
        Task task = findTaskById(taskId);
        validateCanViewTask(task);

        if (files == null || files.isEmpty()) {
            throw new RuntimeException("No files selected");
        }

        List<MultipartFile> validFiles = files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();

        if (validFiles.isEmpty()) {
            throw new RuntimeException("No files selected");
        }

        if (validFiles.size() > MAX_FILES_PER_UPLOAD) {
            throw new RuntimeException("You can upload maximum 5 files at once");
        }

        User currentUser = getCurrentUser();

        return validFiles.stream()
                .map(file -> saveFile(task, currentUser, file))
                .map(this::mapToResponse)
                .toList();
    }

    public List<TaskAttachmentResponse> getAttachmentsByTask(Long taskId) {
        Task task = findTaskById(taskId);
        validateCanViewTask(task);

        return taskAttachmentRepository.findByTask_IdOrderByUploadedAtDesc(taskId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public TaskAttachment getAttachmentEntity(Long attachmentId) {
        TaskAttachment attachment = taskAttachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new RuntimeException("Attachment not found"));

        validateCanViewTask(attachment.getTask());

        return attachment;
    }

    public Resource loadFileAsResource(Long attachmentId) {
        TaskAttachment attachment = getAttachmentEntity(attachmentId);

        try {
            Path filePath = Paths.get(attachment.getFilePath()).normalize();
            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists()) {
                throw new RuntimeException("File not found");
            }

            return resource;
        } catch (MalformedURLException ex) {
            throw new RuntimeException("File not found");
        }
    }

    @Transactional
    public void deleteAttachment(Long attachmentId) {
        TaskAttachment attachment = taskAttachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new RuntimeException("Attachment not found"));

        validateCanDeleteAttachment(attachment);

        try {
            Files.deleteIfExists(Paths.get(attachment.getFilePath()));
        } catch (Exception ignored) {
        }

        taskAttachmentRepository.delete(attachment);
    }

    private TaskAttachment saveFile(Task task, User currentUser, MultipartFile file) {
        validateFile(file);

        try {
            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();

            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            String originalFileName = sanitizeFileName(file.getOriginalFilename());
            String extension = getFileExtension(originalFileName);
            String storedFileName = UUID.randomUUID() + extension;

            Path targetPath = uploadPath.resolve(storedFileName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            TaskAttachment attachment = TaskAttachment.builder()
                    .task(task)
                    .uploadedBy(currentUser)
                    .originalFileName(originalFileName)
                    .storedFileName(storedFileName)
                    .filePath(targetPath.toString())
                    .fileType(file.getContentType())
                    .fileSize(file.getSize())
                    .uploadedAt(LocalDateTime.now())
                    .build();

            return taskAttachmentRepository.save(attachment);

        } catch (Exception ex) {
            throw new RuntimeException("Could not upload file: " + file.getOriginalFilename());
        }
    }

    private void validateFile(MultipartFile file) {
        String originalFileName = sanitizeFileName(file.getOriginalFilename());
        String extension = getFileExtension(originalFileName).toLowerCase();

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new RuntimeException("Each file must not exceed 10MB");
        }

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new RuntimeException("File type is not allowed");
        }
    }

    private String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "unknown-file";
        }

        return Paths.get(fileName).getFileName().toString();
    }

    private String getFileExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf(".");

        if (dotIndex == -1) {
            return "";
        }

        return fileName.substring(dotIndex);
    }

    private Task findTaskById(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("Task not found"));
    }

    private TaskAttachmentResponse mapToResponse(TaskAttachment attachment) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        return TaskAttachmentResponse.builder()
                .id(attachment.getId())
                .taskId(attachment.getTask().getId())
                .uploadedById(attachment.getUploadedBy().getId())
                .uploadedByUsername(attachment.getUploadedBy().getUsername())
                .originalFileName(attachment.getOriginalFileName())
                .fileType(attachment.getFileType())
                .fileSize(attachment.getFileSize())
                .uploadedAt(attachment.getUploadedAt().format(formatter))
                .build();
    }

    private void validateCanViewTask(Task task) {
        User currentUser = getCurrentUser();
        Board board = task.getBoard();

        if (hasRole(currentUser, "ADMIN")) {
            return;
        }

        if (board.getOwner().getId().equals(currentUser.getId())) {
            return;
        }

        if (boardMemberRepository.existsByBoard_IdAndUser_Id(board.getId(), currentUser.getId())) {
            return;
        }

        throw new RuntimeException("You do not have permission to view attachments in this task");
    }

    private void validateCanDeleteAttachment(TaskAttachment attachment) {
        User currentUser = getCurrentUser();
        Board board = attachment.getTask().getBoard();

        if (hasRole(currentUser, "ADMIN")) {
            return;
        }

        if (board.getOwner().getId().equals(currentUser.getId())) {
            return;
        }

        if (attachment.getUploadedBy().getId().equals(currentUser.getId())) {
            return;
        }

        throw new RuntimeException("You do not have permission to delete this attachment");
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