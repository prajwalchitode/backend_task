# Task Management System — Spring Boot Microservices

A production-ready task management backend built with Spring Boot, Spring Cloud, JWT authentication, role-based access control, and MySQL.

---

## Architecture

```
Client
  │
  ▼
┌─────────────────────────────┐
│  API Gateway  :8080          │  ← JWT validation, routing
└────────────┬────────────────┘
             │  Eureka service discovery
    ┌────────┴──────────┐
    ▼                   ▼
┌──────────┐      ┌──────────┐
│Auth Svc  │      │Task Svc  │
│  :8081   │      │  :8082   │
└──────────┘      └──────────┘
    │                   │
    ▼                   ▼
┌──────────┐      ┌──────────┐
│ auth_db  │      │ task_db  │
│  MySQL   │      │  MySQL   │
└──────────┘      └──────────┘

Eureka Server: :8761
```

---

## Services

| Service        | Port | Description                                      |
|----------------|------|--------------------------------------------------|
| eureka-server  | 8761 | Service registry — all services register here    |
| api-gateway    | 8080 | Single entry point, validates JWT, routes traffic|
| auth-service   | 8081 | Registration, login, token refresh               |
| task-service   | 8082 | Task CRUD with RBAC                              |

---

## Tech Stack

- **Java 17** + **Spring Boot 3.2**
- **Spring Cloud 2023** (Eureka, Gateway)
- **Spring Security** (Stateless JWT)
- **JPA / Hibernate** with MySQL
- **JJWT 0.12.3** for token generation
- **Lombok** for boilerplate reduction
- **BCrypt** for password hashing
- **Optimistic Locking** (`@Version`) for concurrent updates

---

## Project Structure

```
task-management/
├── eureka-server/
│   └── src/main/
│       ├── java/com/taskapp/eureka/
│       │   └── EurekaServerApplication.java
│       └── resources/application.properties
│
├── api-gateway/
│   └── src/main/
│       ├── java/com/taskapp/gateway/
│       │   ├── ApiGatewayApplication.java
│       │   ├── config/JwtUtil.java
│       │   └── filter/JwtAuthenticationFilter.java
│       └── resources/application.properties
│
├── auth-service/
│   └── src/main/
│       ├── java/com/taskapp/auth/
│       │   ├── AuthServiceApplication.java
│       │   ├── config/SecurityConfig.java
│       │   ├── controller/AuthController.java
│       │   ├── dto/
│       │   │   ├── request/{RegisterRequest, LoginRequest, RefreshTokenRequest}.java
│       │   │   └── response/{AuthResponse, UserResponse}.java
│       │   ├── entity/{User, Role}.java
│       │   ├── exception/{GlobalExceptionHandler, ErrorResponse, ...}.java
│       │   ├── repository/UserRepository.java
│       │   ├── security/{JwtService, UserDetailsServiceImpl}.java
│       │   └── service/AuthService.java
│       └── resources/application.properties
│
├── task-service/
│   └── src/main/
│       ├── java/com/taskapp/task/
│       │   ├── TaskServiceApplication.java
│       │   ├── config/SecurityConfig.java
│       │   ├── controller/TaskController.java
│       │   ├── dto/
│       │   │   ├── request/{CreateTaskRequest, UpdateTaskRequest}.java
│       │   │   └── response/TaskResponse.java
│       │   ├── entity/{Task, TaskStatus}.java
│       │   ├── exception/{GlobalExceptionHandler, ErrorResponse, ...}.java
│       │   ├── repository/TaskRepository.java
│       │   ├── security/{JwtUtil, JwtAuthenticationFilter}.java
│       │   └── service/TaskService.java
│       └── resources/application.properties
│
└── schema.sql
```

---

## Prerequisites

- Java 17+
- Maven 3.8+
- MySQL 8.0+

---

## Setup & Running

### Step 1 — MySQL Setup

```bash
mysql -u root -p < schema.sql
```

Or update the `spring.datasource.*` properties in each service's `application.properties` to match your credentials.

### Step 2 — Update MySQL Password

In **auth-service** and **task-service** `application.properties`, replace:

```properties
spring.datasource.password=your_mysql_password
```

### Step 3 — Build All Services

```bash
# Build each module
cd eureka-server && mvn clean package -DskipTests && cd ..
cd api-gateway   && mvn clean package -DskipTests && cd ..
cd auth-service  && mvn clean package -DskipTests && cd ..
cd task-service  && mvn clean package -DskipTests && cd ..
```

### Step 4 — Start Services (in order)

```bash
# 1. Eureka Server
java -jar eureka-server/target/eureka-server-1.0.0.jar

# 2. Auth Service
java -jar auth-service/target/auth-service-1.0.0.jar

# 3. Task Service
java -jar task-service/target/task-service-1.0.0.jar

# 4. API Gateway (last — needs other services registered)
java -jar api-gateway/target/api-gateway-1.0.0.jar
```

Eureka Dashboard: http://localhost:8761

---

## API Reference

All requests go through the **API Gateway on port 8080**.

### Auth Endpoints (Public)

#### Register
```
POST /api/auth/register
Content-Type: application/json

{
  "username": "john",
  "email": "john@example.com",
  "password": "secret123",
  "role": "USER"           // optional — defaults to USER; pass "ADMIN" for admin
}

Response 201:
{
  "id": 1,
  "username": "john",
  "email": "john@example.com",
  "role": "USER",
  "createdAt": "2024-01-15T10:00:00"
}
```

#### Login
```
POST /api/auth/login
Content-Type: application/json

{
  "username": "john",
  "password": "secret123"
}

Response 200:
{
  "accessToken":  "eyJhbGci...",
  "refreshToken": "eyJhbGci...",
  "tokenType":    "Bearer",
  "accessTokenExpiresIn": 900,
  "user": { "id": 1, "username": "john", "role": "USER" }
}
```

#### Refresh Token
```
POST /api/auth/refresh-token
Content-Type: application/json

{
  "refreshToken": "eyJhbGci..."
}

Response 200:
{
  "accessToken":  "eyJhbGci...(new)",
  "refreshToken": "eyJhbGci...(rotated)",
  "tokenType":    "Bearer",
  "accessTokenExpiresIn": 900
}
```

---

### Task Endpoints (Protected — Bearer token required)

All task requests need the header:
```
Authorization: Bearer <accessToken>
```

#### Create Task
```
POST /api/tasks
Authorization: Bearer <token>

{
  "title": "Fix login bug",
  "description": "Users can't log in with special chars",
  "status": "PENDING"       // optional: PENDING | IN_PROGRESS | COMPLETED
}

Response 201: TaskResponse
```

#### Get Tasks
```
GET /api/tasks                      // all (admin) or own (user)
GET /api/tasks?status=IN_PROGRESS   // filter by status
Authorization: Bearer <token>

Response 200: [ TaskResponse, ... ]
```

#### Get Single Task
```
GET /api/tasks/{id}
Authorization: Bearer <token>

Response 200: TaskResponse
Response 404: { "message": "Task not found..." }
Response 403: { "message": "You are not allowed to..." }
```

#### Update Task (full update)
```
PUT /api/tasks/{id}
Authorization: Bearer <token>

{
  "title":       "Updated title",
  "description": "Updated description",
  "status":      "IN_PROGRESS"
}

Response 200: TaskResponse
Response 409: { "message": "Task was modified by another request..." }  // concurrency conflict
```

#### Update Task Status (patch)
```
PATCH /api/tasks/{id}/status?status=COMPLETED
Authorization: Bearer <token>

Response 200: TaskResponse
```

#### Delete Task
```
DELETE /api/tasks/{id}
Authorization: Bearer <token>

Response 204: No Content
```

#### [ADMIN ONLY] Get All Tasks by Username
```
GET /api/tasks/user/{username}
Authorization: Bearer <admin-token>

Response 200: [ TaskResponse, ... ]
```

---

### TaskResponse Schema
```json
{
  "id":          1,
  "title":       "Fix login bug",
  "description": "Users can't log in...",
  "status":      "PENDING",
  "createdBy":   "john",
  "createdAt":   "2024-01-15T10:00:00",
  "updatedAt":   "2024-01-15T10:05:00",
  "version":     0
}
```

---

## Roles & Permissions

| Action                   | USER       | ADMIN |
|--------------------------|-----------|-------|
| Register / Login         | ✅        | ✅    |
| Create task              | ✅ (own)  | ✅    |
| Get tasks                | ✅ (own)  | ✅ (all) |
| Get task by ID           | ✅ (own)  | ✅ (any) |
| Update task              | ✅ (own)  | ✅ (any) |
| Delete task              | ✅ (own)  | ✅ (any) |
| Get tasks by username    | ❌        | ✅    |

---

## Token Lifecycle

```
Client                  API Gateway          Auth Service
  │                          │                    │
  │── POST /login ──────────▶│─────────────────▶  │
  │                          │                    │── generate accessToken (15 min)
  │                          │                    │── generate refreshToken (7 days)
  │◀─── {accessToken, refreshToken} ─────────────│
  │                          │                    │
  │── GET /api/tasks ────────▶│                   │
  │     (Bearer accessToken) │── validate JWT ──▶ │
  │                          │◀─ valid ──────────│
  │                          │── route to task-service
  │                          │                    │
  │  [access token expires]  │                    │
  │── POST /refresh-token ──▶│─────────────────▶  │
  │     (refreshToken)       │                    │── validate refresh token
  │                          │                    │── rotate refresh token
  │◀── new accessToken + refreshToken ───────────│
```

---

## Concurrency Handling

Tasks use **optimistic locking** via `@Version`. If two requests update the same task simultaneously:

- First request succeeds and increments `version`
- Second request detects the version mismatch → throws `OptimisticLockException`
- API returns `HTTP 409 Conflict` with a descriptive message
- Client should re-fetch the task and retry

---

## Error Responses

All errors follow this structure:

```json
{
  "timestamp": "2024-01-15T10:00:00",
  "status":    403,
  "error":     "Forbidden",
  "message":   "You are not allowed to modify task with id: 5"
}
```

Validation errors include a `fieldErrors` map:

```json
{
  "timestamp":   "2024-01-15T10:00:00",
  "status":      400,
  "error":       "Validation Failed",
  "message":     "Input validation failed",
  "fieldErrors": {
    "title":    "Task title is required",
    "password": "Password must be at least 6 characters"
  }
}
```

---

## JWT Secret

The JWT secret is a Base64-encoded string shared across all services. To generate your own:

```bash
echo -n "YourSecretKeyHereMinimum32CharsLong!" | base64
```

Update `jwt.secret` in **api-gateway**, **auth-service**, and **task-service** `application.properties` with the same value.

---

## Default Admin Account

Seeded by `schema.sql`:

| Field    | Value              |
|----------|--------------------|
| Username | `admin`            |
| Password | `admin123`         |
| Role     | `ADMIN`            |
