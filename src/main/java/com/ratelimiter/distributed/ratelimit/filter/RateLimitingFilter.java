package com.ratelimiter.distributed.ratelimit.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ratelimiter.distributed.ratelimit.model.RateLimitDecision;
import com.ratelimiter.distributed.ratelimit.model.ResolvedRateLimitPolicy;
import com.ratelimiter.distributed.ratelimit.service.RateLimitPolicyService;
import com.ratelimiter.distributed.ratelimit.service.RedisTokenBucketService;
import com.ratelimiter.distributed.security.ApiKeyPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;

@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final String RATE_LIMITED_PATH_PREFIX = "/api/v1/limited";

    private final RateLimitPolicyService policyService;
    private final RedisTokenBucketService tokenBucketService;
    private final ObjectMapper objectMapper;

    public RateLimitingFilter(
            RateLimitPolicyService policyService,
            RedisTokenBucketService tokenBucketService,
            ObjectMapper objectMapper
    ) {
        this.policyService = policyService;
        this.tokenBucketService = tokenBucketService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(RATE_LIMITED_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof ApiKeyPrincipal principal)) {
            filterChain.doFilter(request, response);
            return;
        }

        ResolvedRateLimitPolicy policy = policyService.resolvePolicy(principal.profile());
        if (!policy.enabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        RateLimitDecision decision = tokenBucketService.consume(principal.clientId(), policy);
        setRateLimitHeaders(response, policy, decision);

        if (!decision.allowed()) {
            writeRateLimitExceeded(response, policy, decision);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void setRateLimitHeaders(
            HttpServletResponse response,
            ResolvedRateLimitPolicy policy,
            RateLimitDecision decision
    ) {
        response.setHeader("X-RateLimit-Policy", policy.policyKey());
        response.setHeader("X-RateLimit-Limit", String.valueOf(policy.burstCapacity()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(decision.remainingTokens()));
        response.setHeader("X-RateLimit-Replenish-Rate", String.valueOf(policy.replenishRate()));
        if (!decision.allowed() && decision.retryAfterSeconds() > 0) {
            response.setHeader("Retry-After", String.valueOf(decision.retryAfterSeconds()));
        }
    }

    private void writeRateLimitExceeded(
            HttpServletResponse response,
            ResolvedRateLimitPolicy policy,
            RateLimitDecision decision
    ) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), Map.of(
                "timestamp", Instant.now(),
                "status", HttpStatus.TOO_MANY_REQUESTS.value(),
                "error", HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase(),
                "message", "Rate limit exceeded for profile '%s'".formatted(policy.policyKey()),
                "retryAfterSeconds", decision.retryAfterSeconds()
        ));
    }
}

