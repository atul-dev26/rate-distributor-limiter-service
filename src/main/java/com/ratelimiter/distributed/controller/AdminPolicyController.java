package com.ratelimiter.distributed.controller;

import com.ratelimiter.distributed.ratelimit.dto.CreatePolicyRequest;
import com.ratelimiter.distributed.ratelimit.dto.PolicyResponse;
import com.ratelimiter.distributed.ratelimit.dto.UpdatePolicyRequest;
import com.ratelimiter.distributed.ratelimit.service.RateLimitPolicyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/policies")
@Tag(name = "Admin Policies", description = "Admin APIs for rate-limit policy management")
public class AdminPolicyController {

    private final RateLimitPolicyService policyService;

    public AdminPolicyController(RateLimitPolicyService policyService) {
        this.policyService = policyService;
    }

    @GetMapping
    @Operation(summary = "List all rate-limit policies")
    public List<PolicyResponse> getAllPolicies() {
        return policyService.getAllPolicies();
    }

    @GetMapping("/{policyKey}")
    @Operation(summary = "Get policy by key")
    public PolicyResponse getPolicy(@PathVariable String policyKey) {
        return policyService.getPolicy(policyKey);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a policy")
    public PolicyResponse createPolicy(@Valid @RequestBody CreatePolicyRequest request) {
        return policyService.createPolicy(request);
    }

    @PutMapping("/{policyKey}")
    @Operation(summary = "Update an existing policy")
    public PolicyResponse updatePolicy(
            @PathVariable String policyKey,
            @Valid @RequestBody UpdatePolicyRequest request
    ) {
        return policyService.updatePolicy(policyKey, request);
    }

    @DeleteMapping("/{policyKey}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a policy")
    public void deletePolicy(@PathVariable String policyKey) {
        policyService.deletePolicy(policyKey);
    }
}

