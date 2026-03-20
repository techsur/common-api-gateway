# inventory-service

`inventory-service` is a standalone Spring Boot application that exposes inventory APIs and an item reservation endpoint.

## Endpoints

- `GET /inventory`
- `GET /inventory/{sku}`
- `POST /inventory/reserve`
- `GET /actuator/health`

## Run locally

```bash
mvn spring-boot:run
```

The application defaults to the `local` profile on port `8083`.
