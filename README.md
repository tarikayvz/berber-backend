# BerberApp — Backend

A REST API for barber shop discovery, appointment scheduling and business management, built with Java 21 and Spring Boot.

[Frontend repository](https://github.com/tarikayvz/berber-frontend)

## Features

- Customer registration, authentication, shop discovery and appointment booking.
- Shop owner management of services, employees, working hours, leave requests and appointments.
- Employee dashboards, appointment workflows and leave requests.
- Administrator approval of shop applications and audit log inspection.
- Appointment reminders, scheduled automation and in-app notifications.

## Technology stack

Java 21, Spring Boot, Spring Security, Spring Data JPA, PostgreSQL 16, Flyway, Maven, OpenAPI, JUnit, Testcontainers and Docker Compose.

## Architecture

```mermaid
flowchart LR
    UI[React / Nginx] --> API[REST controllers]
    API --> Security[Authentication and authorization]
    Security --> Services[Business services]
    Services --> Repositories[JPA repositories]
    Repositories --> DB[(PostgreSQL)]
    Scheduler[Scheduled jobs] --> Services
```

The code is organized into controller, service, repository, entity, DTO, security, configuration, scheduler and exception packages.

## Security and reliability

- Role-based authorization: CUSTOMER, BARBER_OWNER, EMPLOYEE and ADMIN.
- JWT access tokens, refresh-token rotation and session revocation.
- Password hashing, rate limiting and request validation.
- Transactional appointment operations and concurrency checks.
- Audit logs, request identifiers and structured error responses.
- Flyway-managed database migrations and persistent Docker volumes.

## Local setup

Prerequisites: Git and Docker with Compose. Java 21 is needed for local Maven development.

Clone both repositories into sibling directories:

```bash
git clone https://github.com/tarikayvz/berber-backend.git
git clone https://github.com/tarikayvz/berber-frontend.git
cd berber-backend
```

Copy `.env.example` to `.env` and set a strong unique `DB_PASSWORD` and a cryptographically random `JWT_SECRET` (64 random bytes encoded as Base64). Never commit real credentials. Set `SWAGGER_ENABLED=true` only when local API documentation is needed.

```bash
docker compose -f compose.yaml -f compose.frontend.yaml up -d --build --wait
docker compose -f compose.yaml -f compose.frontend.yaml ps
```

| Service | Default local URL |
| --- | --- |
| Web application | http://localhost:8080 |
| API health endpoint | http://localhost:8081/api/hello |
| Swagger UI (when enabled) | http://localhost:8081/swagger-ui.html |

Stop the stack with `docker compose -f compose.yaml -f compose.frontend.yaml down`. Do not add `-v` unless you intend to delete persistent volumes.

## Testing

The reported local backend regression run passed 2,731 tests. Coverage includes authentication, authorization, concurrency, appointments, employee management, notifications and audit logging. This is a historical local result, not a live CI badge or coverage percentage.

```bash
# Linux / macOS
bash ./mvnw test
```

```powershell
# Windows
.\mvnw.cmd test
```

Docker must be running for Testcontainers integration tests.

## Project status

Local development and Docker validation completed. Public hosting, HTTPS, production backups and CI are not yet verified. No live demo is currently documented.
