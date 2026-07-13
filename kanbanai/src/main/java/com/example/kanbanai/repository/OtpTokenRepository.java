package com.example.kanbanai.repository;

import com.example.kanbanai.entity.OtpToken;
import com.example.kanbanai.entity.OtpType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OtpTokenRepository extends JpaRepository<OtpToken, Long> {

    List<OtpToken> findByEmailAndOtpTypeAndUsedFalse(String email, OtpType otpType);

    Optional<OtpToken> findTopByEmailAndOtpCodeAndOtpTypeAndUsedFalseOrderByCreatedAtDesc(
            String email,
            String otpCode,
            OtpType otpType
    );
}