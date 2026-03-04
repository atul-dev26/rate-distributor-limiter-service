package com.ratelimiter.distributed.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Validated
@ConfigurationProperties(prefix = "security.api-keys")
public class ApiKeysProperties {

    @Valid
    private Map<String, ApiKeyMetadata> keys = new HashMap<>();

    public Map<String, ApiKeyMetadata> getKeys() {
        return keys;
    }

    public void setKeys(Map<String, ApiKeyMetadata> keys) {
        this.keys = keys;
    }

    public Optional<ApiKeyMetadata> findByApiKey(String apiKey) {
        return Optional.ofNullable(keys.get(apiKey));
    }

    public static class ApiKeyMetadata {
        @NotBlank
        private String role = "USER";

        @NotBlank
        private String profile = "default";

        @NotBlank
        private String principal = "api-client";

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public String getProfile() {
            return profile;
        }

        public void setProfile(String profile) {
            this.profile = profile;
        }

        public String getPrincipal() {
            return principal;
        }

        public void setPrincipal(String principal) {
            this.principal = principal;
        }
    }
}

