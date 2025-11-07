package com.modak.service;

import com.modak.model.NotificationRateLimit;
import com.modak.storage.RateLimitStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * Implements the Sliding Window algorithm for rate limiting.
 */
@Component
public class RateLimiter {

    private static final Logger logger = LoggerFactory.getLogger(RateLimiter.class);

    private final RateLimitStore store;

    public RateLimiter(RateLimitStore store) {
        this.store = store;
    }


    public boolean allowRequest(String userId, NotificationRateLimit rateLimit) {
        Instant now = Instant.now();
        Instant windowStart = now.minus(rateLimit.timeWindow());

        List<Instant> requestsInWindow = store.getRequestsInWindow(
                userId,
                rateLimit.notificationType(),
                windowStart
        );

        int currentCount = requestsInWindow.size();
        boolean allowed = currentCount < rateLimit.maxRequests();

        if (allowed) {
            store.recordRequest(userId, rateLimit.notificationType(), now);
            logger.info("Request allowed for user: {}, type: {}, count: {}/{}",
                    userId, rateLimit.notificationType(), currentCount + 1, rateLimit.maxRequests());
        } else {
            logger.warn("Request denied for user: {}, type: {}, limit exceeded: {}/{}",
                    userId, rateLimit.notificationType(), currentCount, rateLimit.maxRequests());
        }

        store.cleanup(userId, rateLimit.notificationType(), windowStart);

        return allowed;
    }
}
