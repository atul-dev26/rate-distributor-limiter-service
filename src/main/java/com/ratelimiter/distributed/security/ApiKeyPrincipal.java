package com.ratelimiter.distributed.security;

public record ApiKeyPrincipal(
        String principalName,
        String role,
        String profile,
        String clientId
) {
}

