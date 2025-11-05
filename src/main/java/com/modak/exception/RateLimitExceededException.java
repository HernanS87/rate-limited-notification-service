package com.modak.exception;

/**
 * Exception thrown when a request exceeds the configured rate limit.
 */
public class RateLimitExceededException extends RuntimeException {

    private final String userId;
    private final String notificationType;

    public RateLimitExceededException(String userId, String notificationType) {
        super(String.format("Rate limit exceeded for user '%s' and notification type '%s'",
                userId, notificationType));
        this.userId = userId;
        this.notificationType = notificationType;
    }

    public String getUserId() {
        return userId;
    }

    public String getNotificationType() {
        return notificationType;
    }
}