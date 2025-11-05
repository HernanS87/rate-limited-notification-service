package com.modak.service;

/**
 * Service for sending rate-limited notifications.
 */
public interface NotificationService {
    void send(String type, String userId, String message);
}