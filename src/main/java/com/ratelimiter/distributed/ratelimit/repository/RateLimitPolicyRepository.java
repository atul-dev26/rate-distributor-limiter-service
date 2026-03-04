package com.ratelimiter.distributed.ratelimit.repository;

import com.ratelimiter.distributed.ratelimit.model.RateLimitPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RateLimitPolicyRepository extends JpaRepository<RateLimitPolicy, Long> {

    Optional<RateLimitPolicy> findByPolicyKeyIgnoreCase(String policyKey);
}

