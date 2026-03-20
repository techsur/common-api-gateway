# common-api-gateway

`common-api-gateway` is a Spring Cloud Gateway application that acts as the single entry point for the platform. It is fully configuration-driven: routes, downstream URLs, timeouts, JWT secret, CORS, and active runtime profile all come from YAML and environment variables rather than business code.

## Features

- Path-based routing with method-aware route definitions
- Prefix stripping and route rewrite behavior
- JWT authentication with role-based authorization
- Correlation ID generation and propagation
- Request logging
- In-memory configurable rate limiting
- Retry, circuit breaker, and fallback support
- Configurable maintenance mode
- Write-request JSON content-type validation
- Configurable request payload size protection
- Gateway metadata headers on responses
- Secure default response headers
- CORS configuration
- Consistent JSON error responses
- Actuator health endpoints
- Local, Docker, and Kubernetes profiles with no code changes

## Environment adaptation

The gateway never hardcodes downstream locations in Java code. Route URIs are resolved from these environment variables:

- `USER_SERVICE_URL`
- `ORDER_SERVICE_URL`
- `INVENTORY_SERVICE_URL`
- `AUTH_SERVICE_URL`
- `JWT_SECRET`
- `SPRING_PROFILES_ACTIVE`
- `GATEWAY_MAINTENANCE_MODE`
- `GATEWAY_MAX_REQUEST_SIZE_BYTES`
- `GATEWAY_REQUIRE_JSON_CONTENT_TYPE`
- `GATEWAY_SECURITY_HEADERS_ENABLED`

Profile defaults are provided in `application.yml`:

- `local` uses `localhost`
- `docker` uses container DNS names
- `kubernetes` uses Kubernetes service DNS names

If you provide the environment variables explicitly, they override the profile defaults.

## Traffic flow

In a production-style deployment, the normal request path is:

`client -> load balancer -> common-api-gateway -> backend services`

That means:

- the client should connect to the load balancer or gateway entrypoint
- the gateway should be the public API entrypoint
- backend services should remain internal behind the gateway

Connection model by environment:

- `local`
  - client -> `http://localhost:8080`
  - gateway -> `localhost` service ports
- `docker`
  - client -> `http://localhost:8080`
  - gateway -> Docker DNS names such as `http://user-service:8081`
- `kubernetes`
  - client -> external address of the gateway `LoadBalancer` or Ingress
  - gateway -> Kubernetes service DNS names such as `http://user-service.common-api-gateway.svc.cluster.local:8081`

Downstream connectivity is controlled by:

- `USER_SERVICE_URL`
- `ORDER_SERVICE_URL`
- `INVENTORY_SERVICE_URL`
- `AUTH_SERVICE_URL`

## Run locally

```bash
mvn spring-boot:run
```

Optional overrides:

```bash
set SPRING_PROFILES_ACTIVE=local
set USER_SERVICE_URL=http://localhost:8081
set ORDER_SERVICE_URL=http://localhost:8082
set INVENTORY_SERVICE_URL=http://localhost:8083
set AUTH_SERVICE_URL=http://localhost:8084
set JWT_SECRET=local-development-jwt-secret-key-for-common-api-gateway
set GATEWAY_MAINTENANCE_MODE=false
set GATEWAY_MAX_REQUEST_SIZE_BYTES=1048576
set GATEWAY_REQUIRE_JSON_CONTENT_TYPE=true
set GATEWAY_SECURITY_HEADERS_ENABLED=true
```

## Build container

```bash
docker build -t common-api-gateway:latest .
```

## Actuator

- `GET /actuator/health`
- `GET /actuator/health/liveness`
- `GET /actuator/health/readiness`
- `GET /actuator/info`

## Additional protections

- Maintenance mode can be enabled without changing code
- Write APIs can reject non-JSON content types
- Oversized write requests can be rejected at the gateway
- Responses include `X-Gateway-Name`, `X-Gateway-Version`, `X-Gateway-Profile`, and `X-Response-Time-Ms`
- Security headers such as `X-Content-Type-Options` and `X-Frame-Options` are added by default

## Add a new downstream service

1. Add a new environment variable and profile default in `application.yml`.
2. Add one or more route definitions under `spring.cloud.gateway.routes`.
3. Add authorization rules in `GatewaySecurityConfig`.
4. Add rate limiting or resilience filters in YAML if the new route needs them.
5. Update Docker Compose and Kubernetes manifests with the new service URL.
