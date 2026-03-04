package com.ratelimiter.distributed.ratelimit.service;

import com.ratelimiter.distributed.ratelimit.model.RateLimitDecision;
import com.ratelimiter.distributed.ratelimit.model.ResolvedRateLimitPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class RedisTokenBucketService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RedisTokenBucketService.class);
    private static final long MIN_TTL_MILLIS = 1000L;

    private final StringRedisTemplate redisTemplate;
    private final RedisScript<List> tokenBucketScript;

    public RedisTokenBucketService(StringRedisTemplate redisTemplate, RedisScript<List> tokenBucketScript) {
        this.redisTemplate = redisTemplate;
        this.tokenBucketScript = tokenBucketScript;
    }

    public RateLimitDecision consume(String clientId, ResolvedRateLimitPolicy policy) {
        String baseKey = "rl:%s:%s".formatted(policy.policyKey(), clientId);
        String tokensKey = baseKey + ":tokens";
        String timestampKey = baseKey + ":ts";

        long nowMillis = Instant.now().toEpochMilli();
        long ttlMillis = calculateTtlMillis(policy);

        try {
            List<?> result = redisTemplate.execute(
                    tokenBucketScript,
                    List.of(tokensKey, timestampKey),
                    Integer.toString(policy.replenishRate()),
                    Integer.toString(policy.burstCapacity()),
                    Long.toString(nowMillis),
                    Integer.toString(policy.requestedTokens()),
                    Long.toString(ttlMillis)
            );

            if (result == null || result.size() < 3) {
                LOGGER.warn("Token bucket script returned invalid response. Allowing request by fail-open strategy.");
                return new RateLimitDecision(true, policy.burstCapacity(), 0);
            }

            boolean allowed = toLong(result.get(0)) == 1L;
            long remaining = Math.max(0, toLong(result.get(1)));
            long retryAfterSeconds = (long) Math.ceil(toLong(result.get(2)) / 1000.0);

            return new RateLimitDecision(allowed, remaining, retryAfterSeconds);
        } catch (Exception exception) {
            LOGGER.error("Rate limiting execution failed. Allowing request by fail-open strategy.", exception);
            return new RateLimitDecision(true, policy.burstCapacity(), 0);
        }
    }

    private long calculateTtlMillis(ResolvedRateLimitPolicy policy) {
        double refillWindowSeconds = (double) policy.burstCapacity() / policy.replenishRate();
        return Math.max(MIN_TTL_MILLIS, (long) Math.ceil(refillWindowSeconds * 2_000));
    }

    private long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(Objects.toString(value));
    }
}

