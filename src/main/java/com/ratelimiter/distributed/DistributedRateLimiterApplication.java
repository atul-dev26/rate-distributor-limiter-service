package com.ratelimiter.distributed;

import com.ratelimiter.distributed.config.ApiKeysProperties;
import com.ratelimiter.distributed.config.RateLimiterDefaultsProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({
        ApiKeysProperties.class,
        RateLimiterDefaultsProperties.class
})
public class DistributedRateLimiterApplication {

    public static void main(String[] args) {
        SpringApplication.run(DistributedRateLimiterApplication.class, args);
    }
}

