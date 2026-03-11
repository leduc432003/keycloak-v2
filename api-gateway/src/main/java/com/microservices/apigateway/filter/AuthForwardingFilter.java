package com.microservices.apigateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
public class AuthForwardingFilter extends AbstractGatewayFilterFactory<AuthForwardingFilter.Config> {

    public AuthForwardingFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> ReactiveSecurityContextHolder.getContext()
            .map(securityContext -> securityContext.getAuthentication())
            .filter(authentication -> authentication.getPrincipal() instanceof Jwt)
            .flatMap(authentication -> {
                Jwt jwt = (Jwt) authentication.getPrincipal();
                ServerWebExchange mutatedExchange = mutateExchangeWithJwtHeaders(exchange, jwt);
                return chain.filter(mutatedExchange);
            })
            .switchIfEmpty(chain.filter(exchange)); // Fallback in case there is no auth or permitAll
    }

    private ServerWebExchange mutateExchangeWithJwtHeaders(ServerWebExchange exchange, Jwt jwt) {
        String userId = jwt.getSubject();
        String username = jwt.getClaimAsString("preferred_username");
        String email = jwt.getClaimAsString("email");
        String firstName = jwt.getClaimAsString("given_name");
        String lastName = jwt.getClaimAsString("family_name");

        // Lấy Realm roles (Keycloak payload map)
        List<String> realmRoles = extractRealmRoles(jwt);
        String rolesString = String.join(",", realmRoles);

        log.debug("Forwarding headers - userId: {}, roles: {}", userId, rolesString);

        ServerHttpRequest request = exchange.getRequest().mutate()
            .header("X-User-Id", userId)
            .header("X-User-Name", username != null ? username : "")
            .header("X-User-Email", email != null ? email : "")
            .header("X-User-FirstName", firstName != null ? firstName : "")
            .header("X-User-LastName", lastName != null ? lastName : "")
            .header("X-User-Roles", rolesString)
            .build();

        return exchange.mutate().request(request).build();
    }

    @SuppressWarnings("unchecked")
    private List<String> extractRealmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null && realmAccess.containsKey("roles")) {
            return (List<String>) realmAccess.get("roles");
        }
        return List.of();
    }

    public static class Config {
        // Cấu hình filter nếu cần
    }
}
