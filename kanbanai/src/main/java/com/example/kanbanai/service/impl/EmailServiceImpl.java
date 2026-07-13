package com.example.kanbanai.service.impl;

import com.example.kanbanai.entity.Task;
import com.example.kanbanai.entity.User;
import com.example.kanbanai.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Override
    public void sendVerifyEmailOtp(String toEmail, String otpCode) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(toEmail);
        message.setSubject("Kanban AI - Verify Email");
        message.setText(
                "Xin chào,\n\n" +
                        "Mã OTP xác minh tài khoản của bạn là: " + otpCode + "\n" +
                        "Mã có hiệu lực trong 5 phút.\n\n" +
                        "Kanban AI System"
        );
        mailSender.send(message);
    }

    @Override
    public void sendResetPasswordOtp(String toEmail, String otpCode) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(toEmail);
        message.setSubject("Kanban AI - Reset Password");
        message.setText(
                "Xin chào,\n\n" +
                        "Mã OTP đặt lại mật khẩu của bạn là: " + otpCode + "\n" +
                        "Mã có hiệu lực trong 5 phút.\n\n" +
                        "Nếu bạn không yêu cầu đặt lại mật khẩu, hãy bỏ qua email này.\n\n" +
                        "Kanban AI System"
        );
        mailSender.send(message);
    }

    @Override
    public void sendTaskAssignedEmail(User assignedUser, Task task) {
        if (assignedUser == null || assignedUser.getEmail() == null || task == null) {
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(assignedUser.getEmail());
        message.setSubject("[Kanban AI] Bạn vừa được giao một công việc mới");
        message.setText(
                "Xin chào " + getDisplayName(assignedUser) + ",\n\n" +
                        "Bạn vừa được giao một công việc mới trong hệ thống Kanban AI.\n\n" +
                        "Tên công việc: " + safe(task.getTitle()) + "\n" +
                        "Board: " + getBoardName(task) + "\n" +
                        "Độ ưu tiên: " + (task.getPriority() != null ? task.getPriority().name() : "Chưa có") + "\n" +
                        "Trạng thái: " + (task.getStatus() != null ? task.getStatus().name() : "Chưa có") + "\n" +
                        "Hạn hoàn thành: " + (task.getDueDate() != null ? task.getDueDate().toString() : "Chưa có") + "\n\n" +
                        "Vui lòng đăng nhập hệ thống để xem chi tiết công việc.\n\n" +
                        "Kanban AI System"
        );
        mailSender.send(message);
    }

    @Override
    public void sendTaskDueSoonEmail(User assignedUser, Task task) {
        if (assignedUser == null || assignedUser.getEmail() == null || task == null) {
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(assignedUser.getEmail());
        message.setSubject("[Kanban AI] Công việc của bạn sắp hết hạn");
        message.setText(
                "Xin chào " + getDisplayName(assignedUser) + ",\n\n" +
                        "Một công việc được giao cho bạn sắp hết hạn.\n\n" +
                        "Tên công việc: " + safe(task.getTitle()) + "\n" +
                        "Board: " + getBoardName(task) + "\n" +
                        "Độ ưu tiên: " + (task.getPriority() != null ? task.getPriority().name() : "Chưa có") + "\n" +
                        "Trạng thái: " + (task.getStatus() != null ? task.getStatus().name() : "Chưa có") + "\n" +
                        "Hạn hoàn thành: " + (task.getDueDate() != null ? task.getDueDate().toString() : "Chưa có") + "\n\n" +
                        "Vui lòng kiểm tra và cập nhật tiến độ công việc.\n\n" +
                        "Kanban AI System"
        );
        mailSender.send(message);
    }

    @Override
    public void sendTaskOverdueEmail(User assignedUser, Task task) {
        if (assignedUser == null || assignedUser.getEmail() == null || task == null) {
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(assignedUser.getEmail());
        message.setSubject("[Kanban AI] Công việc của bạn đã hết hạn");
        message.setText(
                "Xin chào " + getDisplayName(assignedUser) + ",\n\n" +
                        "Một công việc được giao cho bạn đã quá hạn.\n\n" +
                        "Tên công việc: " + safe(task.getTitle()) + "\n" +
                        "Board: " + getBoardName(task) + "\n" +
                        "Độ ưu tiên: " + (task.getPriority() != null ? task.getPriority().name() : "Chưa có") + "\n" +
                        "Trạng thái: " + (task.getStatus() != null ? task.getStatus().name() : "Chưa có") + "\n" +
                        "Hạn hoàn thành: " + (task.getDueDate() != null ? task.getDueDate().toString() : "Chưa có") + "\n\n" +
                        "Vui lòng đăng nhập hệ thống để kiểm tra và cập nhật tiến độ.\n\n" +
                        "Kanban AI System"
        );
        mailSender.send(message);
    }

    private String getDisplayName(User user) {
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName();
        }

        if (user.getUsername() != null && !user.getUsername().isBlank()) {
            return user.getUsername();
        }

        return "người dùng";
    }

    private String getBoardName(Task task) {
        if (task.getBoard() != null && task.getBoard().getName() != null) {
            return task.getBoard().getName();
        }

        return "Chưa có";
    }

    private String safe(String value) {
        if (value == null || value.isBlank()) {
            return "Chưa có";
        }

        return value;
    }
}