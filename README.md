# Rate Limited Notification Service

Technical Challenge Solution for Modak - A production-ready notification system with configurable rate limiting using the Sliding Window algorithm and Spring Boot REST API.

## Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Technologies](#technologies)
- [Quick Start](#quick-start)
- [Architecture](#architecture)
- [REST API Documentation](#rest-api-documentation)
- [Design Decisions](#design-decisions)
- [Rate Limit Configuration](#rate-limit-configuration)
- [Testing](#testing)
- [Future Improvements](#future-improvements)
- [Project Structure](#project-structure)

## Overview

This system implements a rate-limited notification service that prevents users from receiving too many notifications within specified time windows. The solution addresses the technical challenge requirements by:

- Enforcing configurable rate limits per notification type
- Rejecting requests that exceed configured thresholds
- Supporting multiple notification types with different rules
- Providing both a standalone core implementation and a REST API

**Rate Limit Examples:**
- **Status**: Maximum 2 per minute
- **News**: Maximum 1 per day
- **Marketing**: Maximum 3 per hour

Requests exceeding these limits are rejected with appropriate error responses.

## Features

- **Sliding Window Algorithm**: Accurate rate limiting that prevents boundary burst abuse
- **Spring Boot REST API**: Production-ready HTTP endpoints with Swagger documentation
- **Thread-Safe Implementation**: Uses `ConcurrentHashMap` for concurrent request handling
- **Configurable Limits**: Easy to add new notification types and rules
- **Per-User Rate Limiting**: Independent limits for each user
- **Clean Architecture**: SOLID principles with dependency injection
- **Comprehensive Testing**: Unit and integration tests for both core and API
- **Dual Mode Operation**: Run as REST API or standalone demo
- **Professional Logging**: SLF4J with Logback for observability

## Technologies

- **Java 17** - Modern Java features (records, var)
- **Spring Boot 3.5.7** - REST API framework
  - Spring Web (REST endpoints)
  - Spring Validation (Bean Validation)
- **SpringDoc OpenAPI 2.8.4** - Swagger UI documentation
- **Maven** - Build and dependency management
- **SLF4J + Logback** - Logging
- **JUnit 5 + Mockito** - Testing framework

## Quick Start

### Prerequisites

- Java 17 or higher
- Maven 3.6+

### Installation

```bash
# Clone the repository
git clone https://github.com/HernanS87/rate-limited-notification-service.git
cd rate-limited-notification-service

# Build the project
mvn clean install

# Run tests
mvn test
```

### Running the Application

#### Option 1: REST API Mode (default)

```bash
mvn spring-boot:run
```

The API will be available at:
- **Base URL**: http://localhost:8080
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **OpenAPI Spec**: http://localhost:8080/v3/api-docs

#### Option 2: Standalone Demo Mode

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--demo"
```

This runs a comprehensive demo showcasing all rate limiting scenarios without starting the web server.

## Architecture

The system follows a layered architecture with clear separation of concerns:

```
┌──────────────────────────────────────┐
│   REST Controller (HTTP Layer)       │
│   - POST /api/notifications          │
│   - GET /api/health                  │
└──────────────┬───────────────────────┘
               │
┌──────────────▼───────────────────────┐
│   NotificationService                │  ← Business Logic
│   (validates & orchestrates)         │
└──────────────┬───────────────────────┘
               │
               ├──→ RateLimiter ────────→ RateLimitStore
               │    (algorithm)            (in-memory)
               │
               └──→ Gateway
                    (notification sender)
```

### Key Components

**API Layer:**
- `NotificationController` - REST endpoints with validation
- `SendNotificationRequest/Response` - DTOs with Bean Validation
- `GlobalExceptionHandler` - Centralized error handling

**Configuration:**
- `RateLimitConfiguration` - Rate limit rules as Spring beans
- `SwaggerConfig` - OpenAPI documentation setup

**Core Business Logic:**
- `NotificationService` - Entry point for sending notifications
- `RateLimiter` - Sliding Window algorithm implementation
- `RateLimitStore` - Storage abstraction for request timestamps
- `Gateway` - Mock notification sender (replaceable)

## REST API Documentation

### Endpoints

#### Send Notification

```http
POST /api/notifications
Content-Type: application/json

{
  "type": "news",
  "userId": "user123",
  "message": "Breaking news!"
}
```

**Responses:**

**200 OK** - Notification sent successfully
```json
{
  "status": "sent",
  "message": "Notification sent successfully"
}
```

**400 Bad Request** - Invalid input or unknown notification type
```json
{
  "status": "error",
  "error": "Unknown notification type: unknown",
  "timestamp": "2025-11-06T12:00:00Z"
}
```

**429 Too Many Requests** - Rate limit exceeded
```json
{
  "status": "rejected",
  "error": "Rate limit exceeded for user 'user123' and notification type 'news'",
  "timestamp": "2025-11-06T12:00:00Z"
}
```

#### Health Check

```http
GET /api/health
```

**200 OK**
```json
{
  "status": "UP"
}
```

### curl Examples

**Success case:**
```bash
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -d '{"type":"news","userId":"user123","message":"Breaking news!"}'
```

**Rate limit exceeded:**
```bash
# Send first notification (OK)
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -d '{"type":"news","userId":"user123","message":"News 1"}'

# Send second notification immediately (REJECTED - limit: 1/day)
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -d '{"type":"news","userId":"user123","message":"News 2"}'
```

**Unknown notification type:**
```bash
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -d '{"type":"unknown","userId":"user123","message":"Test"}'
```

## Design Decisions

### Why Sliding Window over Fixed Window?

**Fixed Window Problem:**
```
Limit: 2 per hour
23:59 → send 2 requests
00:00 → send 2 requests (window resets)
Result: 4 notifications in 1 minute (burst abuse)
```

**Sliding Window Solution:**
```
Limit: 2 per hour
23:59 → send 2 requests
00:00 → REJECT (not 1 hour since first request)
01:00 → ALLOW (1 hour passed since 23:59)
```

The sliding window respects actual time duration, preventing boundary burst abuse.

### Why ConcurrentHashMap?

- **Thread-safety** without external synchronization
- **Performance** - allows concurrent reads
- **Simplicity** - no explicit locking required
- **Production-ready** - handles concurrent HTTP requests

### Why Instant over LocalDateTime?

- **Absolute time** - no timezone ambiguity
- **Universal** - works across distributed systems
- **Standard** - best practice for timestamps in production systems

### Why Interface-Based Design?

The `RateLimitStore` interface allows easy implementation swapping:
- **Current**: `InMemoryRateLimitStore` (ConcurrentHashMap)
- **Future**: `RedisRateLimitStore` for distributed systems
- **Testing**: Easy to mock for unit tests

### Why Java Records?

- **Immutability** - thread-safe by default
- **Conciseness** - auto-generated equals/hashCode/toString
- **Modern Java** - leverages Java 17 features
- **Type-safe** - better than Map<String, Object>

## Rate Limit Configuration

Current rate limits are defined in `RateLimitConfiguration.java`:

| Notification Type | Max Requests | Time Window |
|-------------------|--------------|-------------|
| news              | 1            | 1 day       |
| status            | 2            | 1 minute    |
| marketing         | 3            | 1 hour      |

**Adding new types:**
```java
@Bean
public Map<String, NotificationRateLimit> rateLimits() {
    return Map.of(
        "news", new NotificationRateLimit("news", 1, Duration.ofDays(1)),
        "status", new NotificationRateLimit("status", 2, Duration.ofMinutes(1)),
        "marketing", new NotificationRateLimit("marketing", 3, Duration.ofHours(1)),
        "alerts", new NotificationRateLimit("alerts", 5, Duration.ofMinutes(15)) // New
    );
}
```

## Testing

### Run All Tests

```bash
mvn test
```

### Test Coverage

**Core Tests:**
- `NotificationRateLimitTest` - Model validation and constraints
- `InMemoryRateLimitStoreTest` - Storage operations
- `RateLimiterTest` - Sliding Window algorithm correctness
- `NotificationServiceImplTest` - Service orchestration logic

**API Tests:**
- `NotificationControllerTest` - REST endpoint integration tests
  - Success scenarios (200)
  - Rate limit exceeded (429)
  - Unknown notification type (400)
  - Validation failures (400)
  - Health check (200)

### Run Specific Test Class

```bash
mvn test -Dtest=RateLimiterTest
```

## Future Improvements

### Scalability & Distribution

**Redis Integration:**
- Replace `InMemoryRateLimitStore` with `RedisRateLimitStore`
- Share rate limits across multiple application instances
- Persist rate limit data beyond application lifecycle

**Alternative Algorithms:**
- **Token Bucket**: Allow controlled burst traffic
- **Leaky Bucket**: Smooth out traffic spikes
- **Hybrid approaches**: Combine algorithms for specific use cases

### Async Processing

**Message Queues (Kafka/RabbitMQ):**
- Decouple notification sending from rate limit validation
- Implement retry logic for failed notifications
- Enable event-driven architecture

### Additional Features

- **Database persistence** for audit logs
- **Circuit breakers** for gateway failures
- **Configuration externalization** (application.yml)
- **API versioning** (/v1/, /v2/)
- **Authentication & authorization** (JWT, OAuth2)

## Project Structure

```
rate-limited-notification-service/
├── src/
│   ├── main/java/com/modak/
│   │   ├── api/                          # REST API layer
│   │   │   ├── controller/
│   │   │   │   └── NotificationController.java
│   │   │   ├── dto/
│   │   │   │   ├── SendNotificationRequest.java
│   │   │   │   ├── SendNotificationResponse.java
│   │   │   │   └── ErrorResponse.java
│   │   │   └── exception/
│   │   │       └── GlobalExceptionHandler.java
│   │   ├── config/                       # Spring Configuration
│   │   │   ├── RateLimitConfiguration.java
│   │   │   └── SwaggerConfig.java
│   │   ├── model/
│   │   │   └── NotificationRateLimit.java    # Rate limit rules
│   │   ├── storage/
│   │   │   ├── RateLimitStore.java           # Storage interface
│   │   │   └── InMemoryRateLimitStore.java   # In-memory implementation
│   │   ├── service/
│   │   │   ├── RateLimiter.java              # Sliding Window algorithm
│   │   │   ├── NotificationService.java      # Service interface
│   │   │   └── NotificationServiceImpl.java  # Service implementation
│   │   ├── gateway/
│   │   │   └── Gateway.java                  # Notification sender (mock)
│   │   ├── exception/
│   │   │   └── RateLimitExceededException.java
│   │   └── Application.java                  # Main application (dual mode)
│   └── test/java/com/modak/
│       ├── api/controller/
│       │   └── NotificationControllerTest.java  # API integration tests
│       ├── model/
│       │   └── NotificationRateLimitTest.java
│       ├── storage/
│       │   └── InMemoryRateLimitStoreTest.java
│       └── service/
│           ├── RateLimiterTest.java
│           └── NotificationServiceImplTest.java
├── pom.xml                               # Maven dependencies
└── README.md                             # This file
```

---

**Author**: Hernán Santarelli
**Challenge**: Modak Technical Assessment
**Date**: November 2025
