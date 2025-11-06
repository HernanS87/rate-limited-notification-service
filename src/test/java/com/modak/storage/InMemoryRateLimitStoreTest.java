package com.modak.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRateLimitStoreTest {

    private InMemoryRateLimitStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryRateLimitStore();
    }

    @Test
    void shouldRecordRequest() {
        Instant now = Instant.now();
        store.recordRequest("user1", "news", now);

        List<Instant> requests = store.getRequestsInWindow("user1", "news", now.minus(1, ChronoUnit.HOURS));

        assertEquals(1, requests.size());
        assertEquals(now, requests.get(0));
    }

    @Test
    void shouldRecordMultipleRequests() {
        Instant now = Instant.now();
        store.recordRequest("user1", "news", now.minus(5, ChronoUnit.MINUTES));
        store.recordRequest("user1", "news", now.minus(3, ChronoUnit.MINUTES));
        store.recordRequest("user1", "news", now);

        List<Instant> requests = store.getRequestsInWindow("user1", "news", now.minus(10, ChronoUnit.MINUTES));

        assertEquals(3, requests.size());
    }

    @Test
    void shouldReturnEmptyListForNewUser() {
        Instant now = Instant.now();
        List<Instant> requests = store.getRequestsInWindow("newUser", "news", now.minus(1, ChronoUnit.HOURS));

        assertTrue(requests.isEmpty());
    }

    @Test
    void shouldFilterOldRequests() {
        Instant now = Instant.now();
        Instant old = now.minus(2, ChronoUnit.HOURS);
        Instant recent = now.minus(30, ChronoUnit.MINUTES);

        store.recordRequest("user1", "news", old);
        store.recordRequest("user1", "news", recent);

        List<Instant> requests = store.getRequestsInWindow("user1", "news", now.minus(1, ChronoUnit.HOURS));

        assertEquals(1, requests.size());
        assertEquals(recent, requests.get(0));
    }

    @Test
    void shouldIsolateUsersByKey() {
        Instant now = Instant.now();

        store.recordRequest("user1", "news", now);
        store.recordRequest("user2", "news", now);

        List<Instant> user1Requests = store.getRequestsInWindow("user1", "news", now.minus(1, ChronoUnit.HOURS));
        List<Instant> user2Requests = store.getRequestsInWindow("user2", "news", now.minus(1, ChronoUnit.HOURS));

        assertEquals(1, user1Requests.size());
        assertEquals(1, user2Requests.size());
    }

    @Test
    void shouldIsolateNotificationTypes() {
        Instant now = Instant.now();

        store.recordRequest("user1", "news", now);
        store.recordRequest("user1", "status", now);

        List<Instant> newsRequests = store.getRequestsInWindow("user1", "news", now.minus(1, ChronoUnit.HOURS));
        List<Instant> statusRequests = store.getRequestsInWindow("user1", "status", now.minus(1, ChronoUnit.HOURS));

        assertEquals(1, newsRequests.size());
        assertEquals(1, statusRequests.size());
    }

    @Test
    void shouldCleanupOldRequests() {
        Instant now = Instant.now();
        Instant old = now.minus(2, ChronoUnit.HOURS);
        Instant recent = now.minus(30, ChronoUnit.MINUTES);

        store.recordRequest("user1", "news", old);
        store.recordRequest("user1", "news", recent);

        store.cleanup("user1", "news", now.minus(1, ChronoUnit.HOURS));

        List<Instant> requests = store.getRequestsInWindow("user1", "news", now.minus(10, ChronoUnit.HOURS));

        assertEquals(1, requests.size());
        assertEquals(recent, requests.get(0));
    }

    @Test
    void shouldHandleWindowBoundaryExactly() {
        Instant now = Instant.now();
        Instant boundary = now.minus(1, ChronoUnit.HOURS);

        store.recordRequest("user1", "news", boundary);

        List<Instant> requests = store.getRequestsInWindow("user1", "news", boundary);

        assertEquals(1, requests.size());
    }
}