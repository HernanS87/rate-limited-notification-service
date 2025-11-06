package com.modak.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class NotificationRateLimitTest {

    @Test
    void shouldCreateValidRateLimit() {
        NotificationRateLimit limit = new NotificationRateLimit(
                "news",
                5,
                Duration.ofMinutes(10)
        );

        assertEquals("news", limit.notificationType());
        assertEquals(5, limit.maxRequests());
        assertEquals(Duration.ofMinutes(10), limit.timeWindow());
    }

    @Test
    void shouldRejectNullType() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationRateLimit(null, 5, Duration.ofMinutes(10))
        );
    }

    @Test
    void shouldRejectEmptyType() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationRateLimit("", 5, Duration.ofMinutes(10))
        );
    }

    @Test
    void shouldRejectBlankType() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationRateLimit("   ", 5, Duration.ofMinutes(10))
        );
    }

    @Test
    void shouldRejectZeroMaxRequests() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationRateLimit("news", 0, Duration.ofMinutes(10))
        );
    }

    @Test
    void shouldRejectNegativeMaxRequests() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationRateLimit("news", -1, Duration.ofMinutes(10))
        );
    }

    @Test
    void shouldRejectNullTimeWindow() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationRateLimit("news", 5, null)
        );
    }

    @Test
    void shouldRejectZeroTimeWindow() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationRateLimit("news", 5, Duration.ZERO)
        );
    }

    @Test
    void shouldRejectNegativeTimeWindow() {
        assertThrows(IllegalArgumentException.class, () ->
                new NotificationRateLimit("news", 5, Duration.ofMinutes(-1))
        );
    }
}