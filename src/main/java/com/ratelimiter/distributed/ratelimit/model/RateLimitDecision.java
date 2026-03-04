package com.ratelimiter.distributed.ratelimit.model;

public record RateLimitDecision(
        boolean allowed,
        long remainingTokens,
        long retryAfterSeconds
) {
}

