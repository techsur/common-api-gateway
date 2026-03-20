# user-service

`user-service` is a standalone Spring Boot application that exposes user APIs. It does not know where it is deployed; its runtime behavior is controlled through Spring profiles and environment variables only.

## Endpoints

- `GET /users`
- `GET /users/{id}`
- `POST /users`
- `GET /actuator/health`

## Run locally

```bash
mvn spring-boot:run
```

The application defaults to the `local` profile on port `8081`.

## Build container

```bash
docker build -t user-service:latest .
```
