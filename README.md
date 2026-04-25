# Employee Management API

A production-style REST API built with **Spring Boot 3**, **Java 17**, and **Redis caching**. 
Designed around real-world patterns I've used building HR and payroll microservices — clean 
layered architecture, cache-aside pattern, global exception handling, and input validation.

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.2 |
| Database | PostgreSQL |
| Cache | Redis (Spring Cache abstraction) |
| ORM | Spring Data JPA / Hibernate |
| Validation | Jakarta Bean Validation |
| Build | Maven |
| Testing | JUnit 5, Mockito |

## Architecture

```
┌─────────────────────────────────────────────┐
│                REST Controller               │
│         /api/v1/employees  |  /departments   │
└──────────────────┬──────────────────────────┘
                   │
┌──────────────────▼──────────────────────────┐
│               Service Layer                  │
│    @Cacheable  @CacheEvict  @CachePut        │
└──────┬─────────────────────────┬────────────┘
       │                         │
┌──────▼──────┐          ┌───────▼──────┐
│    Redis    │          │  PostgreSQL   │
│   Cache     │          │  (via JPA)    │
│  (10 min    │          │              │
│    TTL)     │          │              │
└─────────────┘          └──────────────┘
```

**Cache strategy:** Cache-aside pattern. Service checks Redis first on every read. On cache 
miss, fetches from PostgreSQL and populates cache. Write operations evict all related cache 
entries to keep data consistent.

## API Endpoints

### Employees

| Method | Endpoint | Description | Cached |
|--------|----------|-------------|--------|
| GET | `/api/v1/employees` | Get all employees | Yes (10 min) |
| GET | `/api/v1/employees/{id}` | Get employee by ID | Yes (10 min) |
| GET | `/api/v1/employees/department/{id}` | Get by department | Yes (10 min) |
| GET | `/api/v1/employees/search?keyword=` | Search employees | No |
| POST | `/api/v1/employees` | Create employee | Evicts cache |
| PUT | `/api/v1/employees/{id}` | Update employee | Evicts cache |
| PATCH | `/api/v1/employees/{id}/terminate` | Terminate employee | Evicts cache |
| DELETE | `/api/v1/employees/{id}` | Delete employee | Evicts cache |

### Departments

| Method | Endpoint | Description | Cached |
|--------|----------|-------------|--------|
| GET | `/api/v1/departments` | Get all departments | Yes (1 hour) |
| GET | `/api/v1/departments/{id}` | Get by ID | Yes (1 hour) |
| POST | `/api/v1/departments` | Create department | Evicts cache |
| PUT | `/api/v1/departments/{id}` | Update department | Evicts cache |
| DELETE | `/api/v1/departments/{id}` | Delete department | Evicts cache |

## Sample Requests

**Create a department:**
```json
POST /api/v1/departments
{
  "name": "Engineering",
  "code": "ENG",
  "description": "Backend and frontend engineering team"
}
```

**Create an employee:**
```json
POST /api/v1/employees
{
  "firstName": "Ayush",
  "lastName": "Agrawal",
  "email": "ayush@example.com",
  "phoneNumber": "9131787724",
  "designation": "Software Engineer",
  "departmentId": 1,
  "salary": 85000.00,
  "joiningDate": "2023-01-15",
  "status": "ACTIVE"
}
```

**Sample response:**
```json
{
  "success": true,
  "message": "Employee created successfully",
  "data": {
    "id": 1,
    "firstName": "Ayush",
    "lastName": "Agrawal",
    "fullName": "Ayush Agrawal",
    "email": "ayush@example.com",
    "designation": "Software Engineer",
    "departmentId": 1,
    "departmentName": "Engineering",
    "salary": 85000.00,
    "joiningDate": "2023-01-15",
    "status": "ACTIVE",
    "createdAt": "2024-01-15T10:30:00"
  },
  "timestamp": "2024-01-15T10:30:00"
}
```

## How to Run

### Prerequisites
- Java 17+
- PostgreSQL 14+
- Redis (see options below for Windows)

### 1. Set up PostgreSQL

```sql
CREATE DATABASE employee_db;
```

### 2. Set up Redis

**Option A — WSL2 (recommended on Windows):**
```bash
wsl
sudo apt update && sudo apt install redis-server
sudo service redis-server start
```

**Option B — Memurai (Redis-compatible for Windows):**  
Download from [memurai.com](https://www.memurai.com/) — drop-in Redis replacement for Windows.

**Option C — Redis Cloud (free tier, no install needed):**  
Sign up at [redis.io/cloud](https://redis.io/cloud), get connection URL, update `application.properties`.

### 3. Configure application.properties

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/employee_db
spring.datasource.username=your_db_user
spring.datasource.password=your_db_password

spring.data.redis.host=localhost
spring.data.redis.port=6379
```

### 4. Run

```bash
mvn spring-boot:run
```

API available at `http://localhost:8080`

## Caching in Action

Enable cache debug logs to see hits and misses:

```properties
logging.level.org.springframework.cache=DEBUG
```

First request — cache MISS (fetches from DB):
```
Cache miss for key 'employees::1' — fetching from database
```

Second request — cache HIT (served from Redis):
```
Cache hit for key 'employees::1'
```

## Project Structure

```
src/
├── main/
│   ├── java/com/ayush/employeeapi/
│   │   ├── config/          # Redis and cache configuration
│   │   ├── controller/      # REST endpoints
│   │   ├── service/         # Business logic + caching
│   │   ├── repository/      # JPA data access
│   │   ├── model/           # JPA entities
│   │   ├── dto/             # Request/Response objects
│   │   └── exception/       # Global error handling
│   └── resources/
│       └── application.properties
└── test/
    └── java/com/ayush/employeeapi/
        └── service/         # Unit tests
```

## What I Learned / Why I Built This

At Uzio, I implemented Redis caching across multiple microservices to reduce database load 
on high-frequency HR data endpoints (employee lookups, deduction reads, schedule fetches). 
This project is a distilled, standalone version of that pattern — built to demonstrate the 
cache-aside strategy, TTL configuration, and cache eviction on writes.

The terminate endpoint (`PATCH /employees/{id}/terminate`) mirrors real-world HR workflow — 
soft status changes rather than hard deletes, keeping audit history intact.

---

**Author:** Ayush Agrawal  
**LinkedIn:** [linkedin.com/in/ayushagrawal9131](https://www.linkedin.com/in/ayushagrawal9131)  
**Email:** ayushagrawal9131@gmail.com
