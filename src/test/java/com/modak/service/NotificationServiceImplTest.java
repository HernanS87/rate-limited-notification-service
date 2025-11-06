package com.modak.service;

import com.modak.exception.RateLimitExceededException;
import com.modak.gateway.Gateway;
import com.modak.model.NotificationRateLimit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private Gateway gateway;

    @Mock
    private RateLimiter rateLimiter;

    private NotificationService notificationService;
    private Map<String, NotificationRateLimit> rateLimits;

    @BeforeEach
    void setUp() {
        rateLimits = Map.of(
                "news", new NotificationRateLimit("news", 1, Duration.ofDays(1)),
                "status", new NotificationRateLimit("status", 2, Duration.ofMinutes(1)),
                "marketing", new NotificationRateLimit("marketing", 3, Duration.ofHours(1))
        );

        notificationService = new NotificationServiceImpl(gateway, rateLimiter, rateLimits);
    }

    @Test
    void shouldSendNotificationWhenAllowed() {
        when(rateLimiter.allowRequest(any(), any())).thenReturn(true);

        notificationService.send("news", "user1", "Hello");

        verify(rateLimiter).allowRequest(eq("user1"), any(NotificationRateLimit.class));
        verify(gateway).send("user1", "Hello");
    }

    @Test
    void shouldThrowExceptionWhenRateLimitExceeded() {
        when(rateLimiter.allowRequest(any(), any())).thenReturn(false);

        RateLimitExceededException exception = assertThrows(
                RateLimitExceededException.class,
                () -> notificationService.send("news", "user1", "Hello")
        );

        assertEquals("user1", exception.getUserId());
        assertEquals("news", exception.getNotificationType());
        verify(gateway, never()).send(any(), any());
    }

    @Test
    void shouldThrowExceptionForUnknownNotificationType() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> notificationService.send("unknown", "user1", "Hello")
        );

        assertTrue(exception.getMessage().contains("Unknown notification type"));
        verify(rateLimiter, never()).allowRequest(any(), any());
        verify(gateway, never()).send(any(), any());
    }

    @Test
    void shouldPassCorrectRateLimitToRateLimiter() {
        when(rateLimiter.allowRequest(any(), any())).thenReturn(true);

        notificationService.send("status", "user1", "Update");

        verify(rateLimiter).allowRequest(eq("user1"), argThat(limit ->
                limit.notificationType().equals("status") &&
                        limit.maxRequests() == 2 &&
                        limit.timeWindow().equals(Duration.ofMinutes(1))
        ));
    }

    @Test
    void shouldHandleDifferentNotificationTypes() {
        when(rateLimiter.allowRequest(any(), any())).thenReturn(true);

        notificationService.send("news", "user1", "News 1");
        notificationService.send("status", "user1", "Status 1");
        notificationService.send("marketing", "user1", "Promo 1");

        verify(gateway).send("user1", "News 1");
        verify(gateway).send("user1", "Status 1");
        verify(gateway).send("user1", "Promo 1");
    }

    @Test
    void shouldNotSendIfRateLimiterReturnsFalse() {
        when(rateLimiter.allowRequest(any(), any())).thenReturn(false);

        assertThrows(RateLimitExceededException.class,
                () -> notificationService.send("news", "user1", "Hello")
        );

        verify(gateway, never()).send(any(), any());
    }

    @Test
    void shouldPassCorrectParametersToGateway() {
        when(rateLimiter.allowRequest(any(), any())).thenReturn(true);

        notificationService.send("news", "testUser", "Test message");

        verify(gateway).send("testUser", "Test message");
    }

    @Test
    void shouldValidateRateLimitBeforeSending() {
        when(rateLimiter.allowRequest(any(), any())).thenReturn(true);

        notificationService.send("news", "user1", "Hello");

        var inOrder = inOrder(rateLimiter, gateway);
        inOrder.verify(rateLimiter).allowRequest(any(), any());
        inOrder.verify(gateway).send(any(), any());
    }
}