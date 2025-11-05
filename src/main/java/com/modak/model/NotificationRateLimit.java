package com.modak.model;

import java.time.Duration;

public record NotificationRateLimit(
        String notificationType,
        int maxRequests,
        Duration timeWindow
) {
    public NotificationRateLimit {
        if (notificationType == null || notificationType.isBlank()) {
            throw new IllegalArgumentException("Type cannot be null/empty");
        }
        if (maxRequests <= 0) {
            throw new IllegalArgumentException("Max requests must be positive");
        }
        if (timeWindow == null || timeWindow.isZero() || timeWindow.isNegative()) {
            throw new IllegalArgumentException("Time window must be positive");
        }
    }
}