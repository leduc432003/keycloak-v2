package com.microservices.orderservice.context;

import lombok.Builder;
import lombok.Getter;
import java.util.List;

@Getter
@Builder
public class RequestContext {
    private final String userId;
    private final String username;
    private final String email;
    private final List<String> roles;

    public boolean hasRole(String role) { return roles != null && roles.contains(role); }
    public boolean isAdmin() { return hasRole("ADMIN"); }
    public boolean isModerator() { return hasRole("MODERATOR"); }
    public boolean isAdminOrModerator() { return isAdmin() || isModerator(); }
}
