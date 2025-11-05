package com.modak.storage;

import java.time.Instant;
import java.util.List;

/**
 * Storage interface for rate limiting timestamps.
 */
public interface RateLimitStore {

    void recordRequest(String userId, String notificationType, Instant timestamp);

    List<Instant> getRequestsInWindow(String userId, String notificationType, Instant windowStart);

    void cleanup(String userId, String notificationType, Instant before);
}