package com.modak.gateway;

/**
 * Gateway for sending notifications (mock implementation).
 */
public class Gateway {

    public void send(String userId, String message) {
        System.out.println("sending message to user " + userId);
    }
}