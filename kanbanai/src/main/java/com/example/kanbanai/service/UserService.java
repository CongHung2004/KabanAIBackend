package com.example.kanbanai.service;

import com.example.kanbanai.dto.CreateUserRequest;
import com.example.kanbanai.dto.UpdateProfileRequest;
import com.example.kanbanai.dto.UpdateUserStatusRequest;
import com.example.kanbanai.dto.UserResponse;
import com.example.kanbanai.entity.Role;
import com.example.kanbanai.entity.User;
import com.example.kanbanai.entity.UserStatus;
import com.example.kanbanai.repository.RoleRepository;
import com.example.kanbanai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    private static final String AVATAR_UPLOAD_DIR = "uploads/avatars";
    private static final long MAX_AVATAR_SIZE = 5 * 1024 * 1024;

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public UserResponse getCurrentUserProfile() {
        User user = getCurrentUser();
        return mapToResponse(user);
    }

    public UserResponse updateCurrentUserProfile(UpdateProfileRequest request) {
        User currentUser = getCurrentUser();

        boolean emailExists = userRepository.existsByEmail(request.getEmail())
                && !currentUser.getEmail().equalsIgnoreCase(request.getEmail());

        if (emailExists) {
            throw new RuntimeException("Email already exists");
        }

        currentUser.setFullName(request.getFullName());
        currentUser.setEmail(request.getEmail());
        currentUser.setPhone(request.getPhone());
        currentUser.setUpdatedAt(LocalDateTime.now());

        User updatedUser = userRepository.save(currentUser);
        return mapToResponse(updatedUser);
    }

    public UserResponse updateCurrentUserAvatar(MultipartFile file) {
        User currentUser = getCurrentUser();

        if (file == null || file.isEmpty()) {
            throw new RuntimeException("No avatar file selected");
        }

        if (file.getSize() > MAX_AVATAR_SIZE) {
            throw new RuntimeException("Avatar file must not exceed 5MB");
        }

        String originalFileName = file.getOriginalFilename();

        if (originalFileName == null || originalFileName.trim().isEmpty()) {
            throw new RuntimeException("Invalid avatar file name");
        }

        String lowerFileName = originalFileName.toLowerCase();

        boolean validImage =
                lowerFileName.endsWith(".jpg") ||
                        lowerFileName.endsWith(".jpeg") ||
                        lowerFileName.endsWith(".png") ||
                        lowerFileName.endsWith(".webp");

        if (!validImage) {
            throw new RuntimeException("Avatar file type is not allowed");
        }

        try {
            Path uploadPath = Paths.get(AVATAR_UPLOAD_DIR)
                    .toAbsolutePath()
                    .normalize();

            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            String extension = lowerFileName.substring(lowerFileName.lastIndexOf("."));
            String newFileName = "avatar_" + currentUser.getId() + "_" + UUID.randomUUID() + extension;

            Path filePath = uploadPath
                    .resolve(newFileName)
                    .normalize();

            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            String avatarUrl = "/uploads/avatars/" + newFileName;

            currentUser.setAvatarUrl(avatarUrl);
            currentUser.setUpdatedAt(LocalDateTime.now());

            User updatedUser = userRepository.save(currentUser);
            return mapToResponse(updatedUser);

        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("Upload avatar failed: " + e.getMessage());
        }
    }

    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        return mapToResponse(user);
    }

    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already exists");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        Role userRole = roleRepository.findByName("USER")
                .orElseThrow(() -> new RuntimeException("Default role USER not found"));

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .avatarUrl(null)
                .phone(request.getPhone())
                .status(UserStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .roles(Set.of(userRole))
                .build();

        User savedUser = userRepository.save(user);
        return mapToResponse(savedUser);
    }

    public UserResponse updateUserStatus(Long id, UpdateUserStatusRequest request) {
        User targetUser = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        User currentUser = getCurrentUser();

        if (currentUser.getId().equals(targetUser.getId())) {
            throw new RuntimeException("Bạn không thể tự khóa tài khoản của chính mình");
        }

        UserStatus newStatus;

        try {
            newStatus = UserStatus.valueOf(request.getStatus().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Trạng thái tài khoản không hợp lệ");
        }

        targetUser.setStatus(newStatus);
        targetUser.setUpdatedAt(LocalDateTime.now());

        User updatedUser = userRepository.save(targetUser);
        return mapToResponse(updatedUser);
    }

    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        userRepository.delete(user);
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();

        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Current user not found"));
    }

    private UserResponse mapToResponse(User user) {
        Set<String> roleNames = user.getRoles()
                .stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .phone(user.getPhone())
                .status(user.getStatus().name())
                .roles(roleNames)
                .build();
    }
}