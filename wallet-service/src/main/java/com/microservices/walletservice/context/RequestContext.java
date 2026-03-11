package com.microservices.walletservice.context;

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
}
