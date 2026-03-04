# Distributed Rate Limiter Service

A production-style distributed rate limiter built with Spring Boot, Redis, and MySQL.

## Features
- Distributed token bucket algorithm using atomic Redis Lua script
- API key authentication and role-based access control (RBAC)
- Admin API to create/update/delete rate-limit profiles
- MySQL persistence for policies with in-memory cache for fast lookups
- HTTP `429 Too Many Requests` with useful rate-limit headers
- Swagger/OpenAPI documentation
- Dockerized local environment (`app + redis + mysql`)

## Architecture
- Request flow: Client -> Spring Security (API Key) -> Rate Limiting Filter -> Redis -> Decision -> Response
- Policy storage: MySQL (`rate_limit_policies`)
- Distributed state: Redis token bucket per `(profile, client)`
- Fallback safety: application defaults when DB policy is missing

## Tech Stack
- Java 21
- Spring Boot 3
- Redis
- MySQL 8
- Docker + Docker Compose
- JUnit 5 + Mockito

## Quick Start (Docker)
```bash
docker compose up --build
```

Service endpoints:
- App: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health: `http://localhost:8080/actuator/health`

## Run Locally (without Docker)
1. Start Redis and MySQL locally.
2. Set env vars if needed:
```bash
set MYSQL_HOST=localhost
set MYSQL_PORT=3306
set MYSQL_DB=ratelimiter
set MYSQL_USER=ratelimiter
set MYSQL_PASSWORD=ratelimiter
set REDIS_HOST=localhost
set REDIS_PORT=6379
```
3. Run:
```bash
mvn spring-boot:run
```

## Default API Keys
- Admin key: `admin-key-123`
- User key: `client-key-123`

Set header for authenticated calls:
```text
X-API-KEY: <your-key>
```

## Sample API Calls

### 1) Limited endpoint (user)
```bash
curl -H "X-API-KEY: client-key-123" http://localhost:8080/api/v1/limited/messages
```

### 2) List policies (admin)
```bash
curl -H "X-API-KEY: admin-key-123" http://localhost:8080/api/v1/admin/policies
```

### 3) Create new profile (admin)
```bash
curl -X POST http://localhost:8080/api/v1/admin/policies \
  -H "Content-Type: application/json" \
  -H "X-API-KEY: admin-key-123" \
  -d "{\"policyKey\":\"premium\",\"replenishRate\":20,\"burstCapacity\":40,\"requestedTokens\":1,\"enabled\":true,\"description\":\"Premium profile\"}"
```

## Extra Assets
- Architecture details: `docs/ARCHITECTURE.md`
- Estimated load test report: `LOAD_TEST_REPORT_ESTIMATED.md`
- Quick limiter smoke test: `scripts/smoke-test.ps1`

## Resume Highlights
- Designed and implemented a distributed, concurrency-safe limiter using Redis Lua scripting.
- Built secure multi-role backend APIs with policy persistence and admin management.
- Containerized the system and documented operational workflows for production-style deployment.
