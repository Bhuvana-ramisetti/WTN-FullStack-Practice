# KL University — Student Management System

A production-structured, full-stack **Student Management System** for **KL University** built with **Spring Boot 3 (Java 17)** microservices, **Spring Cloud** (Netflix Eureka, API Gateway, OpenFeign, Resilience4J Circuit Breaker), **Apache Kafka**, **MySQL (`studentdb`)**, **JWT Spring Security**, **Swagger / OpenAPI**, and a modern **React JS** dashboard.

---

## Project Structure

```text
WTN-FullStack-Practice/
├── api-gateway/               # Spring Cloud Gateway (Port 8080) - Routing, JWT Filter, CORS, CircuitBreaker
├── course-service/            # Course Management & Kafka Consumer (Port 8082)
├── database/                  # MySQL schema (01_schema.sql) and seed data (02_seed_data.sql)
├── documentation/             # Architecture & design documentation
├── eureka-server/             # Netflix Eureka Service Registry (Port 8761)
├── frontend/                  # React JS + Vite + React Router + Axios Dashboard (Port 3000)
├── marks-service/             # Marks, Total/Average, Grade & Pass/Fail Microservice (Port 8083)
├── postman-collection/        # Importable Postman v2.1 API Collection
├── screenshots/               # Application UI screenshots
├── student-service/           # Auth, Student, Department, Dashboard & Kafka Producer (Port 8081)
├── docker-compose.yml         # Optional MySQL 8 + Zookeeper + Kafka containers
└── README.md
```

---

## Technology Stack

- **Backend:** Java 17, Spring Boot 3.2.5, Spring Web, Spring Data JPA, Hibernate, Spring Security, JJWT 0.12.5, Bean Validation, SpringDoc OpenAPI / Swagger, JUnit 5 & Mockito
- **Microservices:** Netflix Eureka Server, Spring Cloud Gateway, OpenFeign, Resilience4J Circuit Breaker
- **Messaging:** Apache Kafka (`student-events` topic — producer in `student-service`, consumers in `course-service` & `marks-service`)
- **Database:** MySQL 8 (`studentdb`), plus an `h2` Spring profile (`--spring.profiles.active=h2`) for zero-dependency local demos
- **Frontend:** React 18, Vite, React Router DOM v6, Axios, Lucide Icons, Responsive CSS3

---

## Prerequisites & Installation

1. **Java JDK 17** (`java -version`)
2. **Apache Maven 3.9+** (`mvn -version`)
3. **Node.js 20 LTS & npm** (`node -v`, `npm -v`)
4. **MySQL 8.x** (running on `localhost:3306`)
5. **Apache Kafka** (running on `localhost:9092`, or via `docker compose up -d`)

---

## Database Setup (`studentdb`)

Run the SQL scripts against your MySQL instance:

```bash
mysql -u root -p < database/01_schema.sql
mysql -u root -p < database/02_seed_data.sql
```

Environment variables supported by all microservices (`student-service`, `course-service`, `marks-service`):

- `DB_HOST` (default `localhost`)
- `DB_PORT` (default `3306`)
- `DB_NAME` (default `studentdb`)
- `DB_USER` (default `root`)
- `DB_PASSWORD` (default `root`)
- `KAFKA_BOOTSTRAP_SERVERS` (default `localhost:9092`)

---

## Building & Running All Services

Start services in the following order (each in its own terminal):

### 1. Start Infrastructure (Optional Docker Compose for MySQL + Kafka)
```bash
docker compose up -d
```

### 2. Start Eureka Server (`8761`)
```bash
cd eureka-server
mvn spring-boot:run
```
Dashboard: `http://localhost:8761`

### 3. Start Student Service (`8081`)
```bash
cd student-service
mvn spring-boot:run
# Or for instant zero-DB local mode: mvn spring-boot:run -Dspring-boot.run.profiles=h2
```
Swagger UI: `http://localhost:8081/swagger-ui.html`

### 4. Start Course Service (`8082`)
```bash
cd course-service
mvn spring-boot:run
# Or H2 mode: mvn spring-boot:run -Dspring-boot.run.profiles=h2
```
Swagger UI: `http://localhost:8082/swagger-ui.html`

### 5. Start Marks Service (`8083`)
```bash
cd marks-service
mvn spring-boot:run
# Or H2 mode: mvn spring-boot:run -Dspring-boot.run.profiles=h2
```
Swagger UI: `http://localhost:8083/swagger-ui.html`

### 6. Start API Gateway (`8080`)
```bash
cd api-gateway
mvn spring-boot:run
```

### 7. Start React Frontend (`3000`)
```bash
cd frontend
npm install
npm run dev
```
Open: `http://localhost:3000`

---

## Demo Credentials (Pre-seeded)

| Role | Username | Email | Password |
|---|---|---|---|
| **ADMIN** | `admin` | `admin@kluniversity.in` | `Password@123` |
| **FACULTY** | `faculty` | `faculty@kluniversity.in` | `Password@123` |
| **STUDENT** | `student` | `student@kluniversity.in` | `Password@123` |

---

## Running Automated Tests

Run unit & integration tests per microservice:

```bash
cd eureka-server && mvn test
cd ../student-service && mvn test
cd ../course-service && mvn test
cd ../marks-service && mvn test
cd ../api-gateway && mvn test
```

---

## Key Features Implemented

- **Student Management:** CRUD, search by name/email/ID/department, pagination & sorting, Jakarta Bean Validation, custom exceptions (`@RestControllerAdvice`), and Kafka event publishing on `student-events`.
- **Course Management:** CRUD, search/pagination, course assignment to students, OpenFeign student verification with Resilience4J fallback, and Kafka consumer audit log.
- **Marks Management:** Add/update/delete marks, automatic calculation of **total, average, percentage, letter grade (O to F), and PASS/FAIL status**, plus Kafka consumer.
- **Department Management:** Add/view/delete departments and manage students department-wise.
- **Security:** Stateless JWT authentication (`Authorization: Bearer <token>`) enforced at both API Gateway and `student-service`, with role-based permissions (`ADMIN`, `FACULTY`, `STUDENT`).
- **Postman Collection:** Import `postman-collection/Student-Management-System.postman_collection.json` to test all endpoints.

---

## Screenshots

Screenshots of the running application are stored in the [`screenshots/`](./screenshots) directory.
