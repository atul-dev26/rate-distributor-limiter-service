package com.ratelimiter.distributed.ratelimit.model;

public record ResolvedRateLimitPolicy(
        String policyKey,
        int replenishRate,
        int burstCapacity,
        int requestedTokens,
        boolean enabled
) {
}

