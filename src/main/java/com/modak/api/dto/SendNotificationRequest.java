package com.modak.api.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request DTO for sending notifications.
 */
public record SendNotificationRequest(
        @NotBlank(message = "Notification type is required")
        String type,

        @NotBlank(message = "User ID is required")
        String userId,

        @NotBlank(message = "Message is required")
        String message
) {
}
