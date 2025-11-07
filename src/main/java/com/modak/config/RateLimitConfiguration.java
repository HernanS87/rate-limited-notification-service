package com.modak.config;

import com.modak.model.NotificationRateLimit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.Map;

/**
 * Configuration class for rate limiting rules.
 * Defines the rate limits for different notification types.
 */
@Configuration
public class RateLimitConfiguration {

    /**
     * Creates a map of notification rate limits.
     *
     * @return Map with notification type as key and rate limit configuration as value
     */
    @Bean
    public Map<String, NotificationRateLimit> rateLimits() {
        return Map.of(
            "news", new NotificationRateLimit("news", 1, Duration.ofDays(1)),
            "status", new NotificationRateLimit("status", 2, Duration.ofMinutes(1)),
            "marketing", new NotificationRateLimit("marketing", 3, Duration.ofHours(1))
        );
    }
}
