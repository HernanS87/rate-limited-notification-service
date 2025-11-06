package com.modak.service;

import com.modak.model.NotificationRateLimit;
import com.modak.storage.RateLimitStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimiterTest {

    @Mock
    private RateLimitStore store;

    private RateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        rateLimiter = new RateLimiter(store);
    }

    @Test
    void shouldAllowFirstRequest() {
        NotificationRateLimit limit = new NotificationRateLimit("news", 1, Duration.ofDays(1));
        when(store.getRequestsInWindow(any(), any(), any())).thenReturn(Collections.emptyList());

        boolean allowed = rateLimiter.allowRequest("user1", limit);

        assertTrue(allowed);
        verify(store).recordRequest(eq("user1"), eq("news"), any(Instant.class));
    }

    @Test
    void shouldAllowRequestWhenUnderLimit() {
        NotificationRateLimit limit = new NotificationRateLimit("status", 3, Duration.ofMinutes(1));

        List<Instant> previousRequests = List.of(
                Instant.now().minus(Duration.ofSeconds(30)),
                Instant.now().minus(Duration.ofSeconds(10))
        );
        when(store.getRequestsInWindow(any(), any(), any())).thenReturn(previousRequests);

        boolean allowed = rateLimiter.allowRequest("user1", limit);

        assertTrue(allowed);
        verify(store).recordRequest(eq("user1"), eq("status"), any(Instant.class));
    }

    @Test
    void shouldRejectRequestWhenAtLimit() {
        NotificationRateLimit limit = new NotificationRateLimit("news", 1, Duration.ofDays(1));

        List<Instant> previousRequests = List.of(Instant.now().minus(Duration.ofHours(1)));
        when(store.getRequestsInWindow(any(), any(), any())).thenReturn(previousRequests);

        boolean allowed = rateLimiter.allowRequest("user1", limit);

        assertFalse(allowed);
        verify(store, never()).recordRequest(any(), any(), any());
    }

    @Test
    void shouldRejectRequestWhenOverLimit() {
        NotificationRateLimit limit = new NotificationRateLimit("marketing", 3, Duration.ofHours(1));

        List<Instant> previousRequests = List.of(
                Instant.now().minus(Duration.ofMinutes(50)),
                Instant.now().minus(Duration.ofMinutes(30)),
                Instant.now().minus(Duration.ofMinutes(10))
        );
        when(store.getRequestsInWindow(any(), any(), any())).thenReturn(previousRequests);

        boolean allowed = rateLimiter.allowRequest("user1", limit);

        assertFalse(allowed);
        verify(store, never()).recordRequest(any(), any(), any());
    }

    @Test
    void shouldCalculateCorrectWindowStart() {
        NotificationRateLimit limit = new NotificationRateLimit("news", 1, Duration.ofHours(2));
        when(store.getRequestsInWindow(any(), any(), any())).thenReturn(Collections.emptyList());

        rateLimiter.allowRequest("user1", limit);

        ArgumentCaptor<Instant> windowStartCaptor = ArgumentCaptor.forClass(Instant.class);
        verify(store).getRequestsInWindow(eq("user1"), eq("news"), windowStartCaptor.capture());

        Instant windowStart = windowStartCaptor.getValue();
        Instant expectedStart = Instant.now().minus(Duration.ofHours(2));

        long diffSeconds = Math.abs(expectedStart.getEpochSecond() - windowStart.getEpochSecond());
        assertTrue(diffSeconds < 1);
    }

    @Test
    void shouldCallCleanupAfterValidation() {
        NotificationRateLimit limit = new NotificationRateLimit("news", 1, Duration.ofDays(1));
        when(store.getRequestsInWindow(any(), any(), any())).thenReturn(Collections.emptyList());

        rateLimiter.allowRequest("user1", limit);

        verify(store).cleanup(eq("user1"), eq("news"), any(Instant.class));
    }

    @Test
    void shouldPassCorrectParametersToStore() {
        NotificationRateLimit limit = new NotificationRateLimit("status", 2, Duration.ofMinutes(5));
        when(store.getRequestsInWindow(any(), any(), any())).thenReturn(Collections.emptyList());

        rateLimiter.allowRequest("testUser", limit);

        verify(store).getRequestsInWindow(eq("testUser"), eq("status"), any(Instant.class));
        verify(store).recordRequest(eq("testUser"), eq("status"), any(Instant.class));
        verify(store).cleanup(eq("testUser"), eq("status"), any(Instant.class));
    }

    @Test
    void shouldHandleMultipleUsersIndependently() {
        NotificationRateLimit limit = new NotificationRateLimit("news", 1, Duration.ofDays(1));

        when(store.getRequestsInWindow(eq("user1"), any(), any()))
                .thenReturn(List.of(Instant.now()));

        when(store.getRequestsInWindow(eq("user2"), any(), any()))
                .thenReturn(Collections.emptyList());

        boolean user1Allowed = rateLimiter.allowRequest("user1", limit);
        boolean user2Allowed = rateLimiter.allowRequest("user2", limit);

        assertFalse(user1Allowed);
        assertTrue(user2Allowed);
    }
}