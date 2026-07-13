package com.example.kanbanai.service;

import com.example.kanbanai.dto.*;

public interface AuthService {
    MessageResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    MessageResponse verifyEmail(VerifyEmailRequest request);
    MessageResponse resendVerificationOtp(ResendOtpRequest request);
    MessageResponse forgotPassword(ForgotPasswordRequest request);
    MessageResponse resetPassword(ResetPasswordRequest request);
}