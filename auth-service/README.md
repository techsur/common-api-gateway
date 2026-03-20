# auth-service

`auth-service` is a standalone Spring Boot application that issues and validates JWT tokens for the platform.

## Endpoints

- `POST /auth/login`
- `POST /auth/validate`
- `GET /actuator/health`

## Demo credentials

- `admin / admin123!` -> roles `ADMIN`, `USER`
- `user / user123!` -> role `USER`

## Configuration

- `JWT_SECRET`
- `APP_JWT_EXPIRATION_SECONDS`
- `SPRING_PROFILES_ACTIVE`

## Run locally

```bash
mvn spring-boot:run
```

The application defaults to the `local` profile on port `8084`.
