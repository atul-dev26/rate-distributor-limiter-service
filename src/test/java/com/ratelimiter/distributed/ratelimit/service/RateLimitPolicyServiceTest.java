package com.ratelimiter.distributed.ratelimit.service;

import com.ratelimiter.distributed.config.RateLimiterDefaultsProperties;
import com.ratelimiter.distributed.exception.ConflictException;
import com.ratelimiter.distributed.ratelimit.dto.CreatePolicyRequest;
import com.ratelimiter.distributed.ratelimit.model.ResolvedRateLimitPolicy;
import com.ratelimiter.distributed.ratelimit.repository.RateLimitPolicyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitPolicyServiceTest {

    @Mock
    private RateLimitPolicyRepository repository;

    private RateLimitPolicyService service;

    @BeforeEach
    void setUp() {
        RateLimiterDefaultsProperties defaults = new RateLimiterDefaultsProperties();
        defaults.setPolicyKey("default");
        defaults.setReplenishRate(5);
        defaults.setBurstCapacity(10);
        defaults.setRequestedTokens(1);
        defaults.setEnabled(true);
        defaults.setCacheTtlSeconds(30);

        service = new RateLimitPolicyService(repository, defaults);
    }

    @Test
    void resolvePolicyUsesConfigFallbackWhenNoDatabasePolicyExists() {
        when(repository.findByPolicyKeyIgnoreCase("premium")).thenReturn(Optional.empty());
        when(repository.findByPolicyKeyIgnoreCase("default")).thenReturn(Optional.empty());

        ResolvedRateLimitPolicy resolved = service.resolvePolicy("premium");

        assertEquals("default", resolved.policyKey());
        assertEquals(5, resolved.replenishRate());
        assertEquals(10, resolved.burstCapacity());
        assertEquals(1, resolved.requestedTokens());
    }

    @Test
    void createPolicyThrowsConflictWhenPolicyAlreadyExists() {
        CreatePolicyRequest request = new CreatePolicyRequest();
        request.setPolicyKey("default");
        request.setReplenishRate(5);
        request.setBurstCapacity(10);
        request.setRequestedTokens(1);
        request.setEnabled(true);

        when(repository.findByPolicyKeyIgnoreCase("default")).thenReturn(
                Optional.of(new com.ratelimiter.distributed.ratelimit.model.RateLimitPolicy())
        );

        assertThrows(ConflictException.class, () -> service.createPolicy(request));
    }
}
