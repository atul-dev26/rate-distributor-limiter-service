package com.ratelimiter.distributed.ratelimit.service;

import com.ratelimiter.distributed.config.RateLimiterDefaultsProperties;
import com.ratelimiter.distributed.exception.ConflictException;
import com.ratelimiter.distributed.exception.NotFoundException;
import com.ratelimiter.distributed.ratelimit.dto.CreatePolicyRequest;
import com.ratelimiter.distributed.ratelimit.dto.PolicyResponse;
import com.ratelimiter.distributed.ratelimit.dto.UpdatePolicyRequest;
import com.ratelimiter.distributed.ratelimit.model.RateLimitPolicy;
import com.ratelimiter.distributed.ratelimit.model.ResolvedRateLimitPolicy;
import com.ratelimiter.distributed.ratelimit.repository.RateLimitPolicyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitPolicyService {

    private final RateLimitPolicyRepository repository;
    private final RateLimiterDefaultsProperties defaults;
    private final Map<String, CachedPolicy> cache = new ConcurrentHashMap<>();

    public RateLimitPolicyService(RateLimitPolicyRepository repository, RateLimiterDefaultsProperties defaults) {
        this.repository = repository;
        this.defaults = defaults;
    }

    public ResolvedRateLimitPolicy resolvePolicy(String policyKey) {
        String normalized = normalize(policyKey);
        CachedPolicy cached = cache.get(normalized);
        Instant now = Instant.now();

        if (cached != null && cached.expiry().isAfter(now)) {
            return cached.policy();
        }

        ResolvedRateLimitPolicy resolved = repository.findByPolicyKeyIgnoreCase(normalized)
                .map(this::toResolved)
                .or(() -> repository.findByPolicyKeyIgnoreCase(defaults.getPolicyKey()))
                .map(this::toResolved)
                .orElseGet(this::defaultPolicy);

        cache.put(normalized, new CachedPolicy(
                resolved,
                now.plusSeconds(defaults.getCacheTtlSeconds())
        ));
        return resolved;
    }

    public List<PolicyResponse> getAllPolicies() {
        return repository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public PolicyResponse getPolicy(String policyKey) {
        RateLimitPolicy policy = repository.findByPolicyKeyIgnoreCase(normalize(policyKey))
                .orElseThrow(() -> new NotFoundException("Policy not found: " + policyKey));
        return toResponse(policy);
    }

    @Transactional
    public PolicyResponse createPolicy(CreatePolicyRequest request) {
        String key = normalize(request.getPolicyKey());
        if (repository.findByPolicyKeyIgnoreCase(key).isPresent()) {
            throw new ConflictException("Policy already exists: " + key);
        }

        RateLimitPolicy entity = new RateLimitPolicy();
        entity.setPolicyKey(key);
        applyPolicyValues(entity, request.getReplenishRate(), request.getBurstCapacity(),
                request.getRequestedTokens(), request.isEnabled(), request.getDescription());
        RateLimitPolicy saved = repository.save(entity);
        invalidateCacheFor(key);
        return toResponse(saved);
    }

    @Transactional
    public PolicyResponse updatePolicy(String policyKey, UpdatePolicyRequest request) {
        String key = normalize(policyKey);
        RateLimitPolicy entity = repository.findByPolicyKeyIgnoreCase(key)
                .orElseThrow(() -> new NotFoundException("Policy not found: " + policyKey));

        applyPolicyValues(entity, request.getReplenishRate(), request.getBurstCapacity(),
                request.getRequestedTokens(), request.isEnabled(), request.getDescription());

        RateLimitPolicy saved = repository.save(entity);
        invalidateCacheFor(key);
        return toResponse(saved);
    }

    @Transactional
    public void deletePolicy(String policyKey) {
        String key = normalize(policyKey);
        RateLimitPolicy entity = repository.findByPolicyKeyIgnoreCase(key)
                .orElseThrow(() -> new NotFoundException("Policy not found: " + policyKey));
        repository.delete(entity);
        invalidateCacheFor(key);
    }

    private void applyPolicyValues(
            RateLimitPolicy entity,
            int replenishRate,
            int burstCapacity,
            int requestedTokens,
            boolean enabled,
            String description
    ) {
        entity.setReplenishRate(replenishRate);
        entity.setBurstCapacity(burstCapacity);
        entity.setRequestedTokens(requestedTokens);
        entity.setEnabled(enabled);
        entity.setDescription(description);
    }

    private ResolvedRateLimitPolicy toResolved(RateLimitPolicy policy) {
        return new ResolvedRateLimitPolicy(
                policy.getPolicyKey(),
                policy.getReplenishRate(),
                policy.getBurstCapacity(),
                policy.getRequestedTokens(),
                policy.isEnabled()
        );
    }

    private PolicyResponse toResponse(RateLimitPolicy policy) {
        return new PolicyResponse(
                policy.getId(),
                policy.getPolicyKey(),
                policy.getReplenishRate(),
                policy.getBurstCapacity(),
                policy.getRequestedTokens(),
                policy.isEnabled(),
                policy.getDescription(),
                policy.getUpdatedAt()
        );
    }

    private ResolvedRateLimitPolicy defaultPolicy() {
        return new ResolvedRateLimitPolicy(
                defaults.getPolicyKey(),
                defaults.getReplenishRate(),
                defaults.getBurstCapacity(),
                defaults.getRequestedTokens(),
                defaults.isEnabled()
        );
    }

    private void invalidateCacheFor(String key) {
        cache.remove(key);
        cache.clear();
    }

    private String normalize(String policyKey) {
        if (!StringUtils.hasText(policyKey)) {
            return defaults.getPolicyKey().toLowerCase(Locale.ROOT);
        }
        return policyKey.trim().toLowerCase(Locale.ROOT);
    }

    private record CachedPolicy(ResolvedRateLimitPolicy policy, Instant expiry) {
    }
}

