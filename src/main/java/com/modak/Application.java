package com.modak;

import com.modak.exception.RateLimitExceededException;
import com.modak.gateway.Gateway;
import com.modak.model.NotificationRateLimit;
import com.modak.service.NotificationService;
import com.modak.service.NotificationServiceImpl;
import com.modak.service.RateLimiter;
import com.modak.storage.InMemoryRateLimitStore;
import com.modak.storage.RateLimitStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.time.Duration;
import java.util.Map;

/**
 * Main class with demonstration of the rate limiting system.
 */
@SpringBootApplication
public class Application {

    private static final Logger logger = LoggerFactory.getLogger(Application.class);

    public static void main(String[] args) {
        // Check if we should run the demo or start the Spring Boot server
        if (args.length > 0 && args[0].equals("--demo")) {
            runDemo();
        } else {
            // Start Spring Boot application
            SpringApplication.run(Application.class, args);
        }
    }

    /**
     * Runs a standalone demo without Spring Boot.
     * Usage: java -jar app.jar --demo
     */
    public static void runDemo()  {
        logger.info("=== Rate Limited Notification Service Demo ===\n");

        Map<String, NotificationRateLimit> rateLimits = Map.of(
                "status", new NotificationRateLimit("status", 2, Duration.ofMinutes(1)),
                "news", new NotificationRateLimit("news", 1, Duration.ofDays(1)),
                "marketing", new NotificationRateLimit("marketing", 3, Duration.ofHours(1))
        );

        RateLimitStore store = new InMemoryRateLimitStore();
        RateLimiter rateLimiter = new RateLimiter(store);
        Gateway gateway = new Gateway();
        NotificationService service = new NotificationServiceImpl(gateway, rateLimiter, rateLimits);

        demonstrateRateLimiting(service);
    }

    private static void demonstrateRateLimiting(NotificationService service) {

        // === Test 1: Status notifications (limit: 2 per minute) ===
        logger.info("\n--- Test 1: Status notifications (max 2 per minute) ---");
        sendSafe(service, "status", "user1", "status update 1");
        sendSafe(service, "status", "user1", "status update 2");
        sendSafe(service, "status", "user1", "status update 3"); //  Should fail

        // === Test 2: News notifications (limit: 1 per day) ===
        logger.info("\n--- Test 2: News notifications (max 1 per day) ---");
        sendSafe(service, "news", "user1", "daily news 1");
        sendSafe(service, "news", "user1", "daily news 2"); //  Should fail

        // === Test 3: Different users (independent limits) ===
        logger.info("\n--- Test 3: Different users (independent limits) ---");
        sendSafe(service, "news", "user2", "news for user2");

        // === Test 4: Marketing notifications (limit: 3 per hour) ===
        logger.info("\n--- Test 4: Marketing notifications (max 3 per hour) ---");
        sendSafe(service, "marketing", "user3", "promo 1");
        sendSafe(service, "marketing", "user3", "promo 2");
        sendSafe(service, "marketing", "user3", "promo 3");
        sendSafe(service, "marketing", "user3", "promo 4"); //  Should fail

        // === Test 5: Unknown notification type ===
        logger.info("\n--- Test 5: Unknown notification type ---");
        sendSafe(service, "unknown", "user1", "test"); //  Should fail

        logger.info("\n=== Demo completed ===");
    }


    private static void sendSafe(NotificationService service, String type, String userId, String message) {
        try {
            service.send(type, userId, message);
            logger.info(" SUCCESS: Sent {} to {}", type, userId);
        } catch (RateLimitExceededException e) {
            logger.error(" REJECTED: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            logger.error(" ERROR: {}", e.getMessage());
        }
        System.out.println();
    }
}