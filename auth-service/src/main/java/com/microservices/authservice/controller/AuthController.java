package com.microservices.authservice.controller;

import com.microservices.authservice.common.BaseResponse;
import com.microservices.authservice.dto.request.ChangePasswordRequest;
import com.microservices.authservice.dto.request.LoginRequest;
import com.microservices.authservice.dto.request.RefreshTokenRequest;
import com.microservices.authservice.dto.request.RegisterRequest;
import com.microservices.authservice.dto.response.RegisterResponse;
import com.microservices.authservice.dto.response.TokenResponse;
import com.microservices.authservice.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * POST /api/auth/register
     * Đăng ký tài khoản mới
     */
    @PostMapping("/register")
    public ResponseEntity<BaseResponse<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = authService.register(request);
        return ResponseEntity.status(201).body(BaseResponse.created(response));
    }

    /**
     * POST /api/auth/login
     * Đăng nhập → trả access token + refresh token
     */
    @PostMapping("/login")
    public ResponseEntity<BaseResponse<TokenResponse>> login(
            @Valid @RequestBody LoginRequest request) {
        TokenResponse response = authService.login(request);
        return ResponseEntity.ok(BaseResponse.success("Login successful", response));
    }

    /**
     * POST /api/auth/refresh
     * Làm mới token
     */
    @PostMapping("/refresh")
    public ResponseEntity<BaseResponse<TokenResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request) {
        TokenResponse response = authService.refreshToken(request);
        return ResponseEntity.ok(BaseResponse.success("Token refreshed", response));
    }

    /**
     * POST /api/auth/logout
     * Đăng xuất (revoke refresh token)
     */
    @PostMapping("/logout")
    public ResponseEntity<BaseResponse<Void>> logout(
            @Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request.getRefreshToken());
        return ResponseEntity.ok(BaseResponse.noContent("Logged out successfully"));
    }

    /**
     * POST /api/auth/change-password
     * Đổi mật khẩu
     * Header: X-User-Id (set by API Gateway)
     */
    @PostMapping("/change-password")
    public ResponseEntity<BaseResponse<Void>> changePassword(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(userId, request);
        return ResponseEntity.ok(BaseResponse.noContent("Password changed successfully"));
    }
}
