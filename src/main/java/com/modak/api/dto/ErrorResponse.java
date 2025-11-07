package com.modak.api.dto;

import java.time.Instant;

/**
 * Response DTO for error cases.
 */
public record ErrorResponse(
        String status,
        String error,
        String timestamp
) {
    public static ErrorResponse rateLimitExceeded(String message) {
        return new ErrorResponse("rejected", message, Instant.now().toString());
    }

    public static ErrorResponse badRequest(String message) {
        return new ErrorResponse("error", message, Instant.now().toString());
    }

    public static ErrorResponse internalError(String message) {
        return new ErrorResponse("error", message, Instant.now().toString());
    }
}
