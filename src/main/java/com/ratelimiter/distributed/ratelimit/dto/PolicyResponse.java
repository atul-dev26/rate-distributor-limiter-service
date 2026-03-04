package com.ratelimiter.distributed.ratelimit.dto;

import java.time.Instant;

public record PolicyResponse(
        Long id,
        String policyKey,
        int replenishRate,
        int burstCapacity,
        int requestedTokens,
        boolean enabled,
        String description,
        Instant updatedAt
) {
}

