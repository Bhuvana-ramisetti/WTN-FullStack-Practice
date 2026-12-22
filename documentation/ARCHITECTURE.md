# Architecture & File Layout Reference

## 1. System Overview

```
React Frontend (:3000)
        |
        v  (Axios + Bearer JWT)
Spring Cloud API Gateway (:8080)  <--->  Netflix Eureka Server (:8761)
   |             |              |
   v             v              v
student-service  course-service  marks-service
   (:8081)          (:8082)         (:8083)
     |                ^               ^
     |   Kafka Topic: student-events  |
     +----------------+---------------+
     |
     +--- OpenFeign + Resilience4J CircuitBreaker ---> course-service / marks-service
```

## 2. Microservice Responsibilities & Ports

| Service | Port | Package Root | Responsibilities |
|---|---|---|---|
| `eureka-server` | `8761` | `com.wtn.eureka` | Service Discovery registry for all microservices |
| `api-gateway` | `8080` | `com.wtn.gateway` | Single entry point, CORS, JWT verification filter, Eureka routing, Resilience4J fallbacks |
| `student-service` | `8081` | `com.wtn.student` | Auth & JWT, Students CRUD, Departments CRUD, Dashboard Aggregation, Kafka Producer |
| `course-service` | `8082` | `com.wtn.course` | Courses CRUD, Student-Course Enrollment, Feign student check + CircuitBreaker, Kafka Consumer |
| `marks-service` | `8083` | `com.wtn.marks` | Marks CRUD, Total/Average/Percentage/Grade & PASS/FAIL computation, Kafka Consumer |
| `frontend` | `3000` | React + Vite | 9-page interactive dashboard with React Router, protected routes, Axios JWT interceptor |

## 3. Resilience4J Circuit Breakers

- `student-service`: `RemoteIntegrationService` wraps Feign calls to `course-service` and `marks-service` with `@CircuitBreaker` and fallback methods so the Dashboard and Student Details page stay responsive even if downstream services are unavailable.
- `course-service`: `StudentVerificationService` wraps Feign calls to `student-service` with `@CircuitBreaker` and fallback.
- `marks-service`: `MarksIntegrationService` wraps Feign calls to `student-service` and `course-service` with `@CircuitBreaker` and fallbacks.
- `api-gateway`: Route-level `CircuitBreaker` filters redirect failed routes to `/fallback/student`, `/fallback/course`, and `/fallback/marks`.

## 4. Apache Kafka Event Flow

- Topic: `student-events` (3 partitions, created by `KafkaTopicConfig` in `student-service`).
- Producer: `StudentEventProducer` publishes `STUDENT_REGISTERED`, `STUDENT_UPDATED`, and `STUDENT_DELETED` events.
- Consumers:
  - `course-service` (`group-id: course-service-group`) persists consumed events in `student_event_logs`.
  - `marks-service` (`group-id: marks-service-group`) persists consumed events in `student_event_logs`.
