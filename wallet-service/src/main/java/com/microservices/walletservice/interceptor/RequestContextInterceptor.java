package com.microservices.walletservice.interceptor;

import com.microservices.walletservice.context.RequestContext;
import com.microservices.walletservice.context.RequestContextHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Component
public class RequestContextInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String rolesHeader = request.getHeader("X-User-Roles");
        List<String> roles = (rolesHeader != null && !rolesHeader.isBlank())
                ? Arrays.asList(rolesHeader.split(",")) : Collections.emptyList();

        RequestContext ctx = RequestContext.builder()
                .userId(request.getHeader("X-User-Id"))
                .username(request.getHeader("X-User-Name"))
                .email(request.getHeader("X-User-Email"))
                .roles(roles)
                .build();
        RequestContextHolder.set(ctx);
        return true;
    }
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        RequestContextHolder.clear();
    }
}
