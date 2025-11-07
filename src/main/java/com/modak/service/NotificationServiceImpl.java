package com.modak.service;

import com.modak.exception.RateLimitExceededException;
import com.modak.gateway.Gateway;
import com.modak.model.NotificationRateLimit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Orchestrates rate limit validation before sending notifications.
 */
@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationServiceImpl.class);

    private final Gateway gateway;
    private final RateLimiter rateLimiter;
    private final Map<String, NotificationRateLimit> rateLimits;

    public NotificationServiceImpl(
            Gateway gateway,
            RateLimiter rateLimiter,
            Map<String, NotificationRateLimit> rateLimits
    ) {
        this.gateway = gateway;
        this.rateLimiter = rateLimiter;
        this.rateLimits = rateLimits;
    }

    @Override
    public void send(String type, String userId, String message) {
        logger.info("Attempting to send notification - type: {}, user: {}", type, userId);

        NotificationRateLimit rateLimit = rateLimits.get(type);

        if (rateLimit == null) {
            logger.warn("No rate limit configured for type: {}, rejecting request", type);
            throw new IllegalArgumentException("Unknown notification type: " + type);
        }

        if (!rateLimiter.allowRequest(userId, rateLimit)) {
            throw new RateLimitExceededException(userId, type);
        }

        gateway.send(userId, message);
        logger.info("Notification sent successfully - type: {}, user: {}", type, userId);
    }
}