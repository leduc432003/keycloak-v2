package com.microservices.userservice.interceptor;

import com.microservices.userservice.context.RequestContext;
import com.microservices.userservice.context.RequestContextHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Reads user info from headers forwarded by API Gateway and puts into RequestContext.
 * Headers:
 *   X-User-Id       → Keycloak user UUID
 *   X-User-Name     → username
 *   X-User-Email    → email
 *   X-User-Roles    → comma-separated roles, e.g. "ADMIN,USER"
 */
@Slf4j
@Component
public class RequestContextInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String userId = request.getHeader("X-User-Id");
        String username = request.getHeader("X-User-Name");
        String email = request.getHeader("X-User-Email");
        String rolesHeader = request.getHeader("X-User-Roles");

        List<String> roles = (rolesHeader != null && !rolesHeader.isBlank())
                ? Arrays.asList(rolesHeader.split(","))
                : Collections.emptyList();

        RequestContext ctx = RequestContext.builder()
                .userId(userId)
                .username(username)
                .email(email)
                .roles(roles)
                .build();

        RequestContextHolder.set(ctx);
        log.debug("RequestContext set: userId={}, username={}, roles={}", userId, username, roles);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        RequestContextHolder.clear();
    }
}
