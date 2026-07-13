package com.example.kanbanai.service;

import com.example.kanbanai.entity.Task;
import com.example.kanbanai.entity.User;

public interface EmailService {

    void sendVerifyEmailOtp(String toEmail, String otpCode);

    void sendResetPasswordOtp(String toEmail, String otpCode);

    void sendTaskAssignedEmail(User assignedUser, Task task);

    void sendTaskDueSoonEmail(User assignedUser, Task task);

    void sendTaskOverdueEmail(User assignedUser, Task task);
}