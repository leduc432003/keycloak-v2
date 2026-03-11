package com.microservices.authservice.service;

import com.microservices.authservice.dto.request.ChangePasswordRequest;
import com.microservices.authservice.dto.request.LoginRequest;
import com.microservices.authservice.dto.request.RefreshTokenRequest;
import com.microservices.authservice.dto.request.RegisterRequest;
import com.microservices.authservice.dto.response.RegisterResponse;
import com.microservices.authservice.dto.response.TokenResponse;
import com.microservices.authservice.exception.AppException;
import com.microservices.authservice.exception.ErrorCode;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final Keycloak keycloakAdminClient;
    private final RestTemplate restTemplate;

    @Value("${keycloak.auth-server-url}")
    private String authServerUrl;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.client-id}")
    private String clientId;

    @Value("${keycloak.client-secret}")
    private String clientSecret;

    /**
     * Đăng ký tài khoản mới trong Keycloak
     */
    public RegisterResponse register(RegisterRequest request) {
        RealmResource realmResource = keycloakAdminClient.realm(realm);
        UsersResource usersResource = realmResource.users();

        // Kiểm tra username đã tồn tại
        List<UserRepresentation> existingUsers = usersResource.search(request.getUsername(), true);
        if (!existingUsers.isEmpty()) {
            throw new AppException(ErrorCode.USER_ALREADY_EXISTS, "Username already exists: " + request.getUsername());
        }

        // Tạo user representation
        UserRepresentation user = new UserRepresentation();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEnabled(true);
        user.setEmailVerified(true);

        // Set password
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(request.getPassword());
        credential.setTemporary(false);
        user.setCredentials(Collections.singletonList(credential));

        // Tạo user trong Keycloak
        Response response = usersResource.create(user);
        if (response.getStatus() != 201) {
            String error = response.readEntity(String.class);
            log.error("Failed to create user in Keycloak: status={}, error={}", response.getStatus(), error);
            throw new AppException(ErrorCode.KEYCLOAK_ERROR, "Failed to create user: " + error);
        }

        // Lấy ID của user vừa tạo
        String userId = extractCreatedId(response);
        log.info("User created in Keycloak with ID: {}", userId);

        // Gán role USER mặc định
        assignRole(realmResource, userId, "USER");

        return RegisterResponse.builder()
                .userId(userId)
                .username(request.getUsername())
                .email(request.getEmail())
                .message("User registered successfully")
                .build();
    }

    /**
     * Đăng nhập, trả về access token + refresh token
     */
    public TokenResponse login(LoginRequest request) {
        String tokenUrl = authServerUrl + "/realms/" + realm + "/protocol/openid-connect/token";

        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("grant_type", "password");
        formData.add("client_id", clientId);
        formData.add("client_secret", clientSecret);
        formData.add("username", request.getUsername());
        formData.add("password", request.getPassword());

        return exchangeToken(tokenUrl, formData);
    }

    /**
     * Refresh token → lấy cặp token mới
     */
    public TokenResponse refreshToken(RefreshTokenRequest request) {
        String tokenUrl = authServerUrl + "/realms/" + realm + "/protocol/openid-connect/token";

        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("grant_type", "refresh_token");
        formData.add("client_id", clientId);
        formData.add("client_secret", clientSecret);
        formData.add("refresh_token", request.getRefreshToken());

        return exchangeToken(tokenUrl, formData);
    }

    /**
     * Đăng xuất (revoke refresh token)
     */
    public void logout(String refreshToken) {
        String logoutUrl = authServerUrl + "/realms/" + realm + "/protocol/openid-connect/logout";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("client_id", clientId);
        formData.add("client_secret", clientSecret);
        formData.add("refresh_token", refreshToken);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(formData, headers);
        try {
            restTemplate.postForEntity(logoutUrl, entity, Void.class);
            log.info("User logged out successfully");
        } catch (Exception ex) {
            log.warn("Logout error (may be already expired): {}", ex.getMessage());
        }
    }

    /**
     * Đổi mật khẩu
     */
    public void changePassword(String userId, ChangePasswordRequest request) {
        // Verify current password by trying to login
        RealmResource realmResource = keycloakAdminClient.realm(realm);
        UserRepresentation user = realmResource.users().get(userId).toRepresentation();

        // Verify current password
        try {
            LoginRequest loginRequest = new LoginRequest();
            loginRequest.setUsername(user.getUsername());
            loginRequest.setPassword(request.getCurrentPassword());
            login(loginRequest);
        } catch (AppException ex) {
            throw new AppException(ErrorCode.INVALID_CREDENTIALS, "Current password is incorrect");
        }

        // Set new password
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(request.getNewPassword());
        credential.setTemporary(false);

        realmResource.users().get(userId).resetPassword(credential);
        log.info("Password changed for user: {}", userId);
    }

    // ─── Private Helpers ────────────────────────────────────────────────

    private TokenResponse exchangeToken(String url, MultiValueMap<String, String> formData) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(formData, headers);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);
            Map<String, Object> body = response.getBody();
            if (body == null) {
                throw new AppException(ErrorCode.KEYCLOAK_ERROR, "Empty response from Keycloak");
            }

            return TokenResponse.builder()
                    .accessToken((String) body.get("access_token"))
                    .refreshToken((String) body.get("refresh_token"))
                    .tokenType((String) body.getOrDefault("token_type", "Bearer"))
                    .expiresIn(((Number) body.getOrDefault("expires_in", 0)).longValue())
                    .refreshExpiresIn(((Number) body.getOrDefault("refresh_expires_in", 0)).longValue())
                    .build();

        } catch (HttpClientErrorException.Unauthorized ex) {
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        } catch (HttpClientErrorException ex) {
            log.error("Keycloak token error: {}", ex.getResponseBodyAsString());
            throw new AppException(ErrorCode.KEYCLOAK_ERROR, "Keycloak error: " + ex.getMessage());
        }
    }

    private String extractCreatedId(Response response) {
        String location = response.getHeaderString("Location");
        if (location == null) return null;
        return location.substring(location.lastIndexOf("/") + 1);
    }

    private void assignRole(RealmResource realmResource, String userId, String roleName) {
        try {
            RoleRepresentation role = realmResource.roles().get(roleName).toRepresentation();
            realmResource.users().get(userId).roles().realmLevel()
                    .add(Collections.singletonList(role));
            log.info("Role '{}' assigned to user {}", roleName, userId);
        } catch (Exception ex) {
            log.warn("Failed to assign role '{}' to user {}: {}", roleName, userId, ex.getMessage());
        }
    }
}
