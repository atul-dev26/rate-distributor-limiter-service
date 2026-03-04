package com.ratelimiter.distributed.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ratelimiter.distributed.config.ApiKeysProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ApiKeyAuthenticationFilterTest {

    private ApiKeyAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        ApiKeysProperties properties = new ApiKeysProperties();
        ApiKeysProperties.ApiKeyMetadata metadata = new ApiKeysProperties.ApiKeyMetadata();
        metadata.setRole("USER");
        metadata.setProfile("default");
        metadata.setPrincipal("test-user");
        properties.setKeys(Map.of("valid-key", metadata));

        filter = new ApiKeyAuthenticationFilter(properties, new ObjectMapper());
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validApiKeyAuthenticatesRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/limited/messages");
        request.addHeader(ApiKeyAuthenticationFilter.API_KEY_HEADER, "valid-key");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(200, response.getStatus());
    }

    @Test
    void invalidApiKeyReturnsUnauthorized() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/limited/messages");
        request.addHeader(ApiKeyAuthenticationFilter.API_KEY_HEADER, "invalid-key");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNull(authentication);
        assertEquals(401, response.getStatus());
        assertNull(chain.getRequest());
    }
}

