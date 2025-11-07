package com.modak.api.dto;

/**
 * Response DTO for successful notification sending.
 */
public record SendNotificationResponse(
        String status,
        String message
) {
    public static SendNotificationResponse success() {
        return new SendNotificationResponse("sent", "Notification sent successfully");
    }
}
