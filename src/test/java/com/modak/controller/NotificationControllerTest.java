package com.modak.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.modak.api.controller.NotificationController;
import com.modak.api.dto.SendNotificationRequest;
import com.modak.exception.RateLimitExceededException;
import com.modak.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for NotificationController.
 */
@WebMvcTest(NotificationController.class)
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private NotificationService notificationService;

    @Test
    void testSendNotification_Success() throws Exception {
        // Arrange
        var request = new SendNotificationRequest("news", "user123", "Breaking news!");

        // Act & Assert
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("sent"))
                .andExpect(jsonPath("$.message").value("Notification sent successfully"));

        // Verify service was called
        verify(notificationService, times(1)).send("news", "user123", "Breaking news!");
    }

    @Test
    void testSendNotification_RateLimitExceeded() throws Exception {
        // Arrange
        var request = new SendNotificationRequest("news", "user123", "Breaking news!");
        doThrow(new RateLimitExceededException("user123", "news"))
                .when(notificationService)
                .send(anyString(), anyString(), anyString());

        // Act & Assert
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value("rejected"))
                .andExpect(jsonPath("$.error").exists())
                .andExpect(jsonPath("$.timestamp").exists());

        verify(notificationService, times(1)).send("news", "user123", "Breaking news!");
    }

    @Test
    void testSendNotification_UnknownType() throws Exception {
        // Arrange
        var request = new SendNotificationRequest("unknown", "user123", "Test message");
        doThrow(new IllegalArgumentException("Unknown notification type: unknown"))
                .when(notificationService)
                .send(anyString(), anyString(), anyString());

        // Act & Assert
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.error").value("Unknown notification type: unknown"))
                .andExpect(jsonPath("$.timestamp").exists());

        verify(notificationService, times(1)).send("unknown", "user123", "Test message");
    }

    @Test
    void testSendNotification_ValidationFailure_EmptyType() throws Exception {
        // Arrange - empty type
        var request = new SendNotificationRequest("", "user123", "Test message");

        // Act & Assert
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.error").exists())
                .andExpect(jsonPath("$.timestamp").exists());

        // Service should NOT be called due to validation failure
        verify(notificationService, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void testSendNotification_ValidationFailure_EmptyUserId() throws Exception {
        // Arrange - empty userId
        var request = new SendNotificationRequest("news", "", "Test message");

        // Act & Assert
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.error").exists());

        verify(notificationService, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void testSendNotification_ValidationFailure_EmptyMessage() throws Exception {
        // Arrange - empty message
        var request = new SendNotificationRequest("news", "user123", "");

        // Act & Assert
        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.error").exists());

        verify(notificationService, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void testHealthCheck_Success() throws Exception {
        // Act & Assert
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
