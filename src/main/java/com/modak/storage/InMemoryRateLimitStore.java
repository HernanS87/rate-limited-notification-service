package com.modak.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory implementation of rate limit storage.
 * Thread-safe using ConcurrentHashMap.
 */
@Component
public class InMemoryRateLimitStore implements RateLimitStore {

    private static final Logger logger = LoggerFactory.getLogger(InMemoryRateLimitStore.class);

    private final Map<String, Queue<Instant>> requestHistory;

    public InMemoryRateLimitStore() {
        this.requestHistory = new ConcurrentHashMap<>();
    }

    @Override
    public void recordRequest(String userId, String notificationType, Instant timestamp) {
        String key = buildKey(userId, notificationType);
        requestHistory.computeIfAbsent(key, k -> new LinkedList<>()).add(timestamp);
        logger.debug("Recorded request for key: {}, timestamp: {}", key, timestamp);
    }

    @Override
    public List<Instant> getRequestsInWindow(String userId, String notificationType, Instant windowStart) {
        String key = buildKey(userId, notificationType);
        Queue<Instant> timestamps = requestHistory.get(key);

        if (timestamps == null || timestamps.isEmpty()) {
            return Collections.emptyList();
        }

        return timestamps.stream()
                .filter(ts -> ts.isAfter(windowStart) || ts.equals(windowStart))
                .toList();
    }

    @Override
    public void cleanup(String userId, String notificationType, Instant before) {
        String key = buildKey(userId, notificationType);
        Queue<Instant> timestamps = requestHistory.get(key);

        if (timestamps != null) {
            timestamps.removeIf(ts -> ts.isBefore(before));
            logger.debug("Cleaned up old requests for key: {}", key);
        }
    }

    private String buildKey(String userId, String notificationType) {
        return userId + ":" + notificationType;
    }
}