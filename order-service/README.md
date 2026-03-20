# order-service

`order-service` is a standalone Spring Boot application that exposes order APIs and includes optional failure simulation hooks used by the gateway's retry and circuit-breaker flows.

## Endpoints

- `GET /orders`
- `GET /orders/{id}`
- `POST /orders`
- `GET /actuator/health`

## Failure simulation

For demo and testing purposes, `GET` requests can accept `failMode=error` or `failMode=timeout`.

## Run locally

```bash
mvn spring-boot:run
```

The application defaults to the `local` profile on port `8082`.
