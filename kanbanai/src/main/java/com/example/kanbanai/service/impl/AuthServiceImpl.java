package com.example.kanbanai.service.impl;

import com.example.kanbanai.dto.*;
import com.example.kanbanai.entity.*;
import com.example.kanbanai.repository.OtpTokenRepository;
import com.example.kanbanai.repository.RoleRepository;
import com.example.kanbanai.repository.UserRepository;
import com.example.kanbanai.security.JwtService;
import com.example.kanbanai.service.AuthService;
import com.example.kanbanai.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final OtpTokenRepository otpTokenRepository;
    private final EmailService emailService;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public MessageResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already exists");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        Role userRole = roleRepository.findByName("USER")
                .orElseThrow(() -> new RuntimeException("Default role USER not found"));

        Set<Role> roles = new HashSet<>();
        roles.add(userRole);

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .status(UserStatus.INACTIVE)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .roles(roles)
                .build();

        userRepository.save(user);

        invalidateOldOtps(user.getEmail(), OtpType.VERIFY_EMAIL);

        String otpCode = generateOtp();

        OtpToken otpToken = OtpToken.builder()
                .user(user)
                .email(user.getEmail())
                .otpCode(otpCode)
                .otpType(OtpType.VERIFY_EMAIL)
                .expiresAt(LocalDateTime.now().plusMinutes(5))
                .used(false)
                .createdAt(LocalDateTime.now())
                .build();

        otpTokenRepository.save(otpToken);

        try {
            emailService.sendVerifyEmailOtp(user.getEmail(), otpCode);
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to send verification email: " + e.getMessage());
        }

        return new MessageResponse("Register successful. Please verify OTP sent to your email.");
    }

    @Override
    public MessageResponse verifyEmail(VerifyEmailRequest request) {
        OtpToken otpToken = otpTokenRepository
                .findTopByEmailAndOtpCodeAndOtpTypeAndUsedFalseOrderByCreatedAtDesc(
                        request.getEmail(),
                        request.getOtp(),
                        OtpType.VERIFY_EMAIL
                )
                .orElseThrow(() -> new RuntimeException("Invalid OTP or email"));

        if (otpToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP has expired");
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getStatus() == UserStatus.BLOCKED) {
            throw new RuntimeException("Account is blocked");
        }

        if (user.getStatus() == UserStatus.ACTIVE) {
            return new MessageResponse("Account is already verified.");
        }

        user.setStatus(UserStatus.ACTIVE);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        otpToken.setUsed(true);
        otpTokenRepository.save(otpToken);

        return new MessageResponse("Email verified successfully. You can now login.");
    }

    @Override
    public MessageResponse resendVerificationOtp(ResendOtpRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getStatus() == UserStatus.ACTIVE) {
            return new MessageResponse("Account is already verified.");
        }

        if (user.getStatus() == UserStatus.BLOCKED) {
            throw new RuntimeException("Account is blocked");
        }

        invalidateOldOtps(user.getEmail(), OtpType.VERIFY_EMAIL);

        String otpCode = generateOtp();

        OtpToken otpToken = OtpToken.builder()
                .user(user)
                .email(user.getEmail())
                .otpCode(otpCode)
                .otpType(OtpType.VERIFY_EMAIL)
                .expiresAt(LocalDateTime.now().plusMinutes(5))
                .used(false)
                .createdAt(LocalDateTime.now())
                .build();

        otpTokenRepository.save(otpToken);

        try {
            emailService.sendVerifyEmailOtp(user.getEmail(), otpCode);
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to resend verification email: " + e.getMessage());
        }

        return new MessageResponse("Verification OTP has been resent.");
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getStatus() == UserStatus.INACTIVE) {
            throw new RuntimeException("Account is not verified. Please verify your email first.");
        }

        if (user.getStatus() == UserStatus.BLOCKED) {
            throw new RuntimeException("Account is blocked");
        }

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String token = jwtService.generateToken(userDetails);

        String roleName = user.getRoles().stream()
                .findFirst()
                .map(Role::getName)
                .orElse("USER");

        return new AuthResponse(token, user.getUsername(), roleName);
    }

    @Override
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.getEmail()).orElse(null);

        if (user == null || user.getStatus() != UserStatus.ACTIVE) {
            return new MessageResponse("If the email exists in the system, OTP has been sent.");
        }

        invalidateOldOtps(user.getEmail(), OtpType.RESET_PASSWORD);

        String otpCode = generateOtp();

        OtpToken otpToken = OtpToken.builder()
                .user(user)
                .email(user.getEmail())
                .otpCode(otpCode)
                .otpType(OtpType.RESET_PASSWORD)
                .expiresAt(LocalDateTime.now().plusMinutes(5))
                .used(false)
                .createdAt(LocalDateTime.now())
                .build();

        otpTokenRepository.save(otpToken);

        try {
            emailService.sendResetPasswordOtp(user.getEmail(), otpCode);
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to send reset password email: " + e.getMessage());
        }

        return new MessageResponse("If the email exists in the system, OTP has been sent.");
    }

    @Override
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        OtpToken otpToken = otpTokenRepository
                .findTopByEmailAndOtpCodeAndOtpTypeAndUsedFalseOrderByCreatedAtDesc(
                        request.getEmail(),
                        request.getOtp(),
                        OtpType.RESET_PASSWORD
                )
                .orElseThrow(() -> new RuntimeException("Invalid OTP or email"));

        if (otpToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP has expired");
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new RuntimeException("Account is not active");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        invalidateOldOtps(user.getEmail(), OtpType.RESET_PASSWORD);

        return new MessageResponse("Password reset successfully");
    }

    private void invalidateOldOtps(String email, OtpType otpType) {
        List<OtpToken> oldTokens = otpTokenRepository.findByEmailAndOtpTypeAndUsedFalse(email, otpType);
        for (OtpToken token : oldTokens) {
            token.setUsed(true);
        }
        otpTokenRepository.saveAll(oldTokens);
    }

    private String generateOtp() {
        int number = 100000 + secureRandom.nextInt(900000);
        return String.valueOf(number);
    }
}