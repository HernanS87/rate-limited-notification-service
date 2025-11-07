package com.modak.gateway;

import org.springframework.stereotype.Component;

/**
 * Gateway for sending notifications (mock implementation).
 */
@Component
public class Gateway {

    public void send(String userId, String message) {
        System.out.println("sending message to user " + userId);
    }
}