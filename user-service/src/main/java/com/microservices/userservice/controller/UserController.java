package com.microservices.userservice.controller;

import com.microservices.userservice.common.BaseResponse;
import com.microservices.userservice.common.PageResponse;
import com.microservices.userservice.dto.request.UpdateProfileRequest;
import com.microservices.userservice.dto.response.UserResponse;
import com.microservices.userservice.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * POST /api/users/sync
     * Sync user from Keycloak (called internally by API Gateway after JWT verify)
     */
    @PostMapping("/sync")
    public ResponseEntity<BaseResponse<UserResponse>> syncUser(
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Name") String username,
            @RequestHeader("X-User-Email") String email,
            @RequestHeader(value = "X-User-FirstName", required = false) String firstName,
            @RequestHeader(value = "X-User-LastName", required = false) String lastName) {
        UserResponse response = userService.syncUser(userId, username, email, firstName, lastName);
        return ResponseEntity.ok(BaseResponse.success(response));
    }

    /**
     * GET /api/users/me
     * Xem profile của mình
     */
    @GetMapping("/me")
    public ResponseEntity<BaseResponse<UserResponse>> getMyProfile() {
        return ResponseEntity.ok(BaseResponse.success(userService.getMyProfile()));
    }

    /**
     * PUT /api/users/me
     * Cập nhật profile của mình
     */
    @PutMapping("/me")
    public ResponseEntity<BaseResponse<UserResponse>> updateMyProfile(
            @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(BaseResponse.success(userService.updateMyProfile(request)));
    }

    /**
     * GET /api/users?page=0&size=10
     * Xem danh sách users (ADMIN/MOD)
     */
    @GetMapping
    public ResponseEntity<BaseResponse<PageResponse<UserResponse>>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(BaseResponse.success(userService.getAllUsers(page, size)));
    }

    /**
     * GET /api/users/{id}
     * Xem thông tin user cụ thể (ADMIN/MOD)
     */
    @GetMapping("/{id}")
    public ResponseEntity<BaseResponse<UserResponse>> getUserById(@PathVariable String id) {
        return ResponseEntity.ok(BaseResponse.success(userService.getUserById(id)));
    }

    /**
     * PUT /api/users/{id}/ban
     * Ban user (ADMIN only)
     */
    @PutMapping("/{id}/ban")
    public ResponseEntity<BaseResponse<UserResponse>> banUser(@PathVariable String id) {
        return ResponseEntity.ok(BaseResponse.success("User banned", userService.banUser(id)));
    }

    /**
     * DELETE /api/users/{id}
     * Xóa user (ADMIN only) - soft delete
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<BaseResponse<Void>> deleteUser(@PathVariable String id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(BaseResponse.noContent("User deleted"));
    }
}
