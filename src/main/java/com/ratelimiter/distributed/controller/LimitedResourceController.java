package com.ratelimiter.distributed.controller;

import com.ratelimiter.distributed.security.ApiKeyPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/limited")
@Tag(name = "Limited APIs", description = "Rate-limited endpoints")
public class LimitedResourceController {

    @GetMapping("/messages")
    @Operation(summary = "Get a sample rate-limited message")
    public Map<String, Object> message(@AuthenticationPrincipal ApiKeyPrincipal principal) {
        String principalName = principal != null ? principal.principalName() : "anonymous";
        String profile = principal != null ? principal.profile() : "default";

        return Map.of(
                "timestamp", Instant.now(),
                "message", "Request accepted by distributed limiter",
                "principal", principalName,
                "profile", profile
        );
    }
}

