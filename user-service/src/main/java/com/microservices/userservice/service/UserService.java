package com.microservices.userservice.service;

import com.microservices.userservice.common.PageResponse;
import com.microservices.userservice.context.RequestContext;
import com.microservices.userservice.context.RequestContextHolder;
import com.microservices.userservice.dto.request.UpdateProfileRequest;
import com.microservices.userservice.dto.response.UserResponse;
import com.microservices.userservice.entity.User;
import com.microservices.userservice.exception.AppException;
import com.microservices.userservice.exception.ErrorCode;
import com.microservices.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    /**
     * Sync user from Keycloak when they first access the system.
     * Called from API Gateway after JWT verification.
     */
    @Transactional
    public UserResponse syncUser(String keycloakId, String username, String email,
                                  String firstName, String lastName) {
        return userRepository.findByKeycloakId(keycloakId)
                .map(existing -> {
                    // Update profile if changed
                    existing.setEmail(email);
                    existing.setUsername(username);
                    if (firstName != null) existing.setFirstName(firstName);
                    if (lastName != null) existing.setLastName(lastName);
                    return UserResponse.from(userRepository.save(existing));
                })
                .orElseGet(() -> {
                    User newUser = new User();
                    newUser.setKeycloakId(keycloakId);
                    newUser.setUsername(username);
                    newUser.setEmail(email);
                    newUser.setFirstName(firstName);
                    newUser.setLastName(lastName);
                    newUser.setStatus(User.UserStatus.ACTIVE);
                    log.info("Syncing new user from Keycloak: {}", username);
                    return UserResponse.from(userRepository.save(newUser));
                });
    }

    /**
     * Get own profile (any authenticated user)
     */
    public UserResponse getMyProfile() {
        RequestContext ctx = RequestContextHolder.get();
        User user = findByKeycloakIdOrThrow(ctx.getUserId());
        return UserResponse.from(user);
    }

    /**
     * Update own profile
     */
    @Transactional
    public UserResponse updateMyProfile(UpdateProfileRequest request) {
        RequestContext ctx = RequestContextHolder.get();
        User user = findByKeycloakIdOrThrow(ctx.getUserId());

        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getAvatarUrl() != null) user.setAvatarUrl(request.getAvatarUrl());
        if (request.getBio() != null) user.setBio(request.getBio());

        return UserResponse.from(userRepository.save(user));
    }

    /**
     * Get user by ID (ADMIN/MODERATOR only)
     */
    public UserResponse getUserById(String id) {
        RequestContext ctx = RequestContextHolder.get();
        if (!ctx.isAdminOrModerator()) {
            throw new AppException(ErrorCode.ACCESS_DENIED, "Only ADMIN or MODERATOR can view other users");
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, "User not found: " + id));
        return UserResponse.from(user);
    }

    /**
     * List all users (ADMIN/MODERATOR only)
     */
    public PageResponse<UserResponse> getAllUsers(int page, int size) {
        RequestContext ctx = RequestContextHolder.get();
        if (!ctx.isAdminOrModerator()) {
            throw new AppException(ErrorCode.ACCESS_DENIED, "Only ADMIN or MODERATOR can list users");
        }

        Page<User> usersPage = userRepository.findAll(PageRequest.of(page, size));
        return PageResponse.<UserResponse>builder()
                .items(usersPage.getContent().stream().map(UserResponse::from).toList())
                .page(page)
                .size(size)
                .totalElements(usersPage.getTotalElements())
                .totalPages(usersPage.getTotalPages())
                .build();
    }

    /**
     * Ban user (ADMIN only)
     */
    @Transactional
    public UserResponse banUser(String userId) {
        RequestContext ctx = RequestContextHolder.get();
        if (!ctx.isAdmin()) {
            throw new AppException(ErrorCode.ACCESS_DENIED, "Only ADMIN can ban users");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if (user.getKeycloakId().equals(ctx.getUserId())) {
            throw new AppException(ErrorCode.BAD_REQUEST, "Cannot ban yourself");
        }

        user.setStatus(User.UserStatus.BANNED);
        log.info("User {} banned by admin {}", userId, ctx.getUserId());
        return UserResponse.from(userRepository.save(user));
    }

    /**
     * Delete user (ADMIN only) - soft delete
     */
    @Transactional
    public void deleteUser(String userId) {
        RequestContext ctx = RequestContextHolder.get();
        if (!ctx.isAdmin()) {
            throw new AppException(ErrorCode.ACCESS_DENIED, "Only ADMIN can delete users");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if (user.getKeycloakId().equals(ctx.getUserId())) {
            throw new AppException(ErrorCode.BAD_REQUEST, "Cannot delete yourself");
        }

        user.setStatus(User.UserStatus.DELETED);
        userRepository.save(user);
        log.info("User {} soft-deleted by admin {}", userId, ctx.getUserId());
    }

    // ─── Helpers ────────────────────────────────────────────────────────

    private User findByKeycloakIdOrThrow(String keycloakId) {
        return userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND,
                        "User not synced yet, keycloakId=" + keycloakId));
    }
}
