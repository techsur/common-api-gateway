# common-api-gateway platform

This repository contains a production-style, environment-adaptive API gateway platform built as five fully independent Spring Boot applications.

The solution follows these rules:

- No multi-module Maven build
- No shared runtime library/module
- No hardcoded downstream URLs in business code
- No code changes between local, Docker, and Kubernetes-style environments
- Environment behavior comes from YAML configuration and environment variables only

## 1. Technology stack

- Java 21
- Spring Boot 3.3.x
- Spring Cloud Gateway
- Maven
- REST APIs
- YAML configuration
- Docker
- Kubernetes manifests

## 2. Projects in this workspace

Each application is standalone and has its own `pom.xml`, `src/main/java`, `application.yml`, `Dockerfile`, and `README.md`.

```text
.
|-- README.md
|-- docker-compose.yml
|-- k8s
|   |-- namespace.yml
|   |-- platform-configmap.yml
|   |-- platform-secret.yml
|   |-- common-api-gateway.yml
|   |-- user-service.yml
|   |-- order-service.yml
|   |-- inventory-service.yml
|   `-- auth-service.yml
|-- common-api-gateway
|-- user-service
|-- order-service
|-- inventory-service
`-- auth-service
```

## 3. What each application does

### 3.1 common-api-gateway

The gateway is the single entry point to the platform.

Implemented features:

- Path-based routing
- Method-based routing
- Prefix stripping
- Request logging
- Correlation ID generation and propagation
- JWT validation
- Role-based access control for `ADMIN` and `USER`
- Rate limiting
- Retry support
- Circuit breaker with fallback
- Timeout configuration
- CORS support
- Consistent JSON error responses
- Global exception handling
- Actuator endpoints and health checks
- Configurable maintenance mode
- Write-request JSON content-type validation
- Configurable request payload size protection
- Gateway response metadata headers
- Secure default response headers
- Profiles for `local`, `docker`, and `kubernetes`

### 3.1.1 Gateway feature checklist

This section maps the implemented gateway behavior directly to the requested feature set.

- Path-based routing
- Method-based routing where useful
- Path rewrite and prefix stripping
- Request logging
- Correlation ID generation and propagation
- JWT authentication
- Role-based access control for `ADMIN` and `USER`
- Rate limiting
- Circuit breaker with fallback
- Retry support
- Timeout configuration
- CORS support
- Global exception handling
- Consistent JSON error responses
- Actuator endpoints
- Health checks
- Configuration via environment variables
- Maintenance mode
- Write-request validation
- Request payload size guard
- Response metadata headers
- Security response headers
- Profiles for `local`, `docker`, and `kubernetes`
- No code change across environments

### 3.1.2 Where each gateway feature is implemented

| Feature | Implementation |
|---|---|
| Path-based and method-based routing | `common-api-gateway/src/main/resources/application.yml` |
| Path rewrite / prefix stripping | `common-api-gateway/src/main/resources/application.yml` |
| Request logging | `common-api-gateway/src/main/java/com/example/commonapigateway/filter/RequestLoggingGlobalFilter.java` |
| Correlation ID propagation | `common-api-gateway/src/main/java/com/example/commonapigateway/filter/CorrelationIdGlobalFilter.java` |
| JWT authentication and role-based access | `common-api-gateway/src/main/java/com/example/commonapigateway/config/GatewaySecurityConfig.java` |
| Rate limiting | `common-api-gateway/src/main/java/com/example/commonapigateway/filter/LocalRateLimiterGatewayFilterFactory.java` |
| Retry, circuit breaker, fallback, and timeout settings | `common-api-gateway/src/main/resources/application.yml` |
| Fallback response handler | `common-api-gateway/src/main/java/com/example/commonapigateway/controller/FallbackController.java` |
| Global exception handling and JSON errors | `common-api-gateway/src/main/java/com/example/commonapigateway/exception/GatewayGlobalErrorHandler.java` |
| CORS support | `common-api-gateway/src/main/java/com/example/commonapigateway/config/GatewaySecurityConfig.java` |
| Actuator and health probes | `common-api-gateway/src/main/resources/application.yml` |
| Maintenance mode and request validation | `common-api-gateway/src/main/java/com/example/commonapigateway/filter/GatewayAccessPolicyGlobalFilter.java` |
| Gateway response metadata and security headers | `common-api-gateway/src/main/java/com/example/commonapigateway/filter/GatewayResponseHeaderGlobalFilter.java` |
| Environment-driven portability | `common-api-gateway/src/main/resources/application.yml`, `docker-compose.yml`, and `k8s/` manifests |

### 3.2 user-service

Exposes:

- `GET /users`
- `GET /users/{id}`
- `POST /users`

### 3.3 order-service

Exposes:

- `GET /orders`
- `GET /orders/{id}`
- `POST /orders`

Also supports failure simulation for resilience testing:

- `?failMode=error`
- `?failMode=timeout`

### 3.4 inventory-service

Exposes:

- `GET /inventory`
- `GET /inventory/{sku}`
- `POST /inventory/reserve`

### 3.5 auth-service

Exposes:

- `POST /auth/login`
- `POST /auth/validate`

Demo users:

- `admin / admin123!` -> roles `ADMIN`, `USER`
- `user / user123!` -> role `USER`

### 3.6 End-to-end traffic flow

Yes, in a production-style deployment the normal request path is:

`client -> load balancer -> API gateway -> backend services`

The important rule is:

- Clients should connect to the load balancer or gateway entrypoint
- Clients should not call backend services directly in production
- The gateway is the policy enforcement point for auth, routing, rate limiting, retries, fallback, and cross-cutting controls

Architecture flow:

```mermaid
flowchart LR
    client["Client / Frontend / Mobile App"]
    lb["Load Balancer / Ingress / Reverse Proxy"]
    gw["common-api-gateway"]
    auth["auth-service"]
    user["user-service"]
    order["order-service"]
    inventory["inventory-service"]

    client --> lb
    lb --> gw
    gw --> auth
    gw --> user
    gw --> order
    gw --> inventory
```

### 3.7 How the connections work

#### Client to load balancer

The client connects to the public entrypoint.

Examples:

- Local without a separate load balancer:
  - client connects directly to `http://localhost:8080`
- Docker Compose without a separate load balancer:
  - client connects directly to `http://localhost:8080`
- Kubernetes:
  - client connects to the external IP or hostname of the `LoadBalancer` service or Ingress

If you place a dedicated load balancer in front of the gateway, it should forward traffic to the gateway only, not to backend services.

#### Load balancer to gateway

The load balancer forwards incoming HTTP traffic to the gateway listener.

Gateway listener:

- `common-api-gateway` on port `8080`

Examples:

- Local reverse proxy or load balancer -> `http://localhost:8080`
- Docker reverse proxy container -> `http://common-api-gateway:8080`
- Kubernetes `Service` / Ingress backend -> `common-api-gateway` service on port `8080`

#### Gateway to backend services

The gateway forwards requests to internal services using configured downstream URLs.

These are controlled by environment variables:

- `USER_SERVICE_URL`
- `ORDER_SERVICE_URL`
- `INVENTORY_SERVICE_URL`
- `AUTH_SERVICE_URL`

The gateway never hardcodes these URLs in Java code.

#### Backend services to clients

In the intended production design, backend services do not talk directly to external clients.

They are internal downstream services behind the gateway.

## 3.8 Connection model by environment

| Environment | Client connects to | Gateway connects to | Notes |
|---|---|---|---|
| Local | `http://localhost:8080` | `http://localhost:8081`, `8082`, `8083`, `8084` | No separate load balancer is required for development |
| Docker Compose | `http://localhost:8080` | `http://user-service:8081`, `http://order-service:8082`, `http://inventory-service:8083`, `http://auth-service:8084` | Docker DNS resolves service names |
| Kubernetes | External LB / Ingress for gateway | Kubernetes service DNS names | Backend services stay internal via `ClusterIP` |

### 3.9 How to connect to the load balancer and services

#### In local development

There is no mandatory external load balancer in front of the gateway.

You normally connect like this:

- Client -> `http://localhost:8080`
- Gateway -> service localhost ports via configured env defaults

So in local mode, the gateway itself behaves as the main entrypoint.

#### In Docker Compose

The repository currently exposes the gateway on host port `8080`, so clients connect to:

- `http://localhost:8080`

Internally, the gateway talks to services using Docker service names:

- `http://user-service:8081`
- `http://order-service:8082`
- `http://inventory-service:8083`
- `http://auth-service:8084`

If you want a true external load balancer in Docker, add a reverse proxy such as NGINX, Traefik, or HAProxy in front of `common-api-gateway`, and point it to:

- `http://common-api-gateway:8080`

#### In Kubernetes

The Kubernetes manifests already model the correct production-style pattern:

- `common-api-gateway` is exposed as a `LoadBalancer` service
- backend services are exposed as internal `ClusterIP` services

So the traffic path becomes:

- Client -> external load balancer address of `common-api-gateway`
- Gateway -> internal Kubernetes service DNS names

Examples of internal service DNS names:

- `http://user-service.common-api-gateway.svc.cluster.local:8081`
- `http://order-service.common-api-gateway.svc.cluster.local:8082`
- `http://inventory-service.common-api-gateway.svc.cluster.local:8083`
- `http://auth-service.common-api-gateway.svc.cluster.local:8084`

### 3.10 Important access rule

Use the gateway as the public entrypoint.

Recommended production access policy:

- Public/external:
  - load balancer
  - API gateway
- Internal only:
  - `user-service`
  - `order-service`
  - `inventory-service`
  - `auth-service`

Direct access to backend services should be limited to development, debugging, or internal platform traffic.

## 4. How environment adaptation works

The same application binaries are used in every environment. Only configuration changes.

### 4.1 Profiles

- `local`
- `docker`
- `kubernetes`

### 4.2 Core environment variables

The gateway reads these values:

| Variable | Purpose |
|---|---|
| `USER_SERVICE_URL` | Downstream URL for `user-service` |
| `ORDER_SERVICE_URL` | Downstream URL for `order-service` |
| `INVENTORY_SERVICE_URL` | Downstream URL for `inventory-service` |
| `AUTH_SERVICE_URL` | Downstream URL for `auth-service` |
| `JWT_SECRET` | Secret used by `auth-service` to sign JWTs and by the gateway to validate them |
| `SPRING_PROFILES_ACTIVE` | Selects `local`, `docker`, or `kubernetes` |
| `APP_JWT_EXPIRATION_SECONDS` | Auth token lifetime |
| `CORS_ALLOWED_ORIGINS` | Gateway CORS origins |
| `GATEWAY_MAINTENANCE_MODE` | Enables gateway-wide maintenance mode for API traffic |
| `GATEWAY_MAX_REQUEST_SIZE_BYTES` | Maximum allowed request payload size for write APIs |
| `GATEWAY_REQUIRE_JSON_CONTENT_TYPE` | Enforces `application/json` on write APIs |
| `GATEWAY_SECURITY_HEADERS_ENABLED` | Enables security response headers |

### 4.3 Default values by environment

The defaults come from `application.yml`.

| Environment | Gateway profile | Service location style |
|---|---|---|
| Local | `local` | `localhost` ports |
| Docker | `docker` | Docker container DNS names |
| Kubernetes | `kubernetes` | Kubernetes service DNS names |

### 4.4 Why this satisfies portability

- Java code does not contain fixed downstream hostnames
- Only config and environment variables decide where traffic goes
- The same gateway jar can run locally, in Docker, or in Kubernetes
- The same backend service jars can run in any environment without code edits

## 5. Security and route behavior

### 5.1 Public routes

- `POST /api/v1/auth/login`
- `POST /api/v1/auth/validate`
- `GET /api/v1/inventory`
- `GET /api/v1/inventory/{sku}`

### 5.2 Protected routes

- `GET /api/v1/users` -> `USER` or `ADMIN`
- `GET /api/v1/users/{id}` -> `USER` or `ADMIN`
- `POST /api/v1/users` -> `ADMIN`
- `GET /api/v1/orders` -> `USER` or `ADMIN`
- `GET /api/v1/orders/{id}` -> `USER` or `ADMIN`
- `POST /api/v1/orders` -> `USER` or `ADMIN`
- `POST /api/v1/inventory/reserve` -> `ADMIN`

### 5.3 Gateway routing behavior

- Routes are defined in `common-api-gateway/src/main/resources/application.yml`
- The gateway strips `/api/v1` before forwarding downstream
- Example:
  - External request: `/api/v1/users/1`
  - Downstream request: `/users/1`

### 5.4 Resilience behavior

- Login route is rate limited
- User GET route is rate limited
- Inventory GET route supports retry
- Order GET route supports retry + circuit breaker + fallback
- Gateway timeout settings are externalized

### 5.5 Additional gateway protections and response features

- Maintenance mode can be enabled through environment configuration
- Write APIs can enforce `application/json` content type
- Oversized write requests are rejected at the gateway
- Gateway responses include metadata headers such as:
  - `X-Gateway-Name`
  - `X-Gateway-Version`
  - `X-Gateway-Profile`
  - `X-Response-Time-Ms`
- Security headers are added to responses, including:
  - `X-Content-Type-Options`
  - `X-Frame-Options`
  - `Referrer-Policy`
  - `Permissions-Policy`

## 6. Consistent error response format

The gateway and services return JSON errors with a consistent shape:

```json
{
  "timestamp": "2026-03-20T10:15:30.123+05:30",
  "status": 401,
  "error": "Unauthorized",
  "message": "Authentication is required to access this resource.",
  "path": "/api/v1/users",
  "correlationId": "2d3f4c49-0f67-4518-8948-59f68d1dbecc"
}
```

## 7. Prerequisites

Before running the platform, make sure these tools are installed:

- Java 21
- Maven 3.9+
- Docker Desktop for Docker Compose usage
- `kubectl` for Kubernetes deployment
- A Kubernetes cluster if you want to run the manifests

## 8. Step-by-step local run with Maven

This is the simplest way to run the full platform on your machine.

### Step 1: Build each standalone application

Open PowerShell in the repository root and run:

```powershell
Set-Location auth-service
mvn clean package
Set-Location ..

Set-Location user-service
mvn clean package
Set-Location ..

Set-Location order-service
mvn clean package
Set-Location ..

Set-Location inventory-service
mvn clean package
Set-Location ..

Set-Location common-api-gateway
mvn clean package
Set-Location ..
```

### Step 2: Start the services in separate terminals

Open 5 terminals.

Terminal 1:

```powershell
Set-Location auth-service
mvn spring-boot:run
```

Terminal 2:

```powershell
Set-Location user-service
mvn spring-boot:run
```

Terminal 3:

```powershell
Set-Location order-service
mvn spring-boot:run
```

Terminal 4:

```powershell
Set-Location inventory-service
mvn spring-boot:run
```

Terminal 5:

```powershell
Set-Location common-api-gateway
mvn spring-boot:run
```

### Step 3: Confirm health endpoints

Run these from a new terminal:

```powershell
Invoke-RestMethod http://localhost:8084/actuator/health
Invoke-RestMethod http://localhost:8081/actuator/health
Invoke-RestMethod http://localhost:8082/actuator/health
Invoke-RestMethod http://localhost:8083/actuator/health
Invoke-RestMethod http://localhost:8080/actuator/health
```

Expected result for each:

```json
{
  "status": "UP"
}
```

### Step 4: Call a public endpoint through the gateway

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/inventory
```

### Step 5: Login and get a JWT

```powershell
$loginBody = @{
  username = "admin"
  password = "admin123!"
} | ConvertTo-Json

$loginResponse = Invoke-RestMethod `
  -Method Post `
  -Uri http://localhost:8080/api/v1/auth/login `
  -ContentType "application/json" `
  -Body $loginBody

$loginResponse
```

### Step 6: Save the token to a variable

```powershell
$token = $loginResponse.accessToken
```

### Step 7: Call a protected endpoint

```powershell
Invoke-RestMethod `
  -Method Get `
  -Uri http://localhost:8080/api/v1/users `
  -Headers @{ Authorization = "Bearer $token" }
```

### Step 8: Test an invalid token

```powershell
try {
  Invoke-RestMethod `
    -Method Get `
    -Uri http://localhost:8080/api/v1/users `
    -Headers @{ Authorization = "Bearer invalid-token" }
} catch {
  $_.ErrorDetails.Message
}
```

### Step 9: Test rate limiting

Run the login request more than 5 times inside one minute:

```powershell
1..6 | ForEach-Object {
  try {
    Invoke-RestMethod `
      -Method Post `
      -Uri http://localhost:8080/api/v1/auth/login `
      -ContentType "application/json" `
      -Body '{"username":"user","password":"user123!"}'
  } catch {
    $_.ErrorDetails.Message
  }
}
```

Expected result:

- One of the requests should eventually return HTTP `429 Too Many Requests`

### Step 10: Test circuit breaker fallback

```powershell
try {
  Invoke-RestMethod `
    -Method Get `
    -Uri "http://localhost:8080/api/v1/orders?failMode=timeout" `
    -Headers @{ Authorization = "Bearer $token" }
} catch {
  $_.ErrorDetails.Message
}
```

Expected behavior:

- Gateway retries the request
- Order route trips timeout/fallback behavior
- A fallback JSON response is returned by the gateway

### Step 11: Optional test for maintenance mode

Start the gateway with maintenance mode enabled:

```powershell
$env:GATEWAY_MAINTENANCE_MODE = "true"
Set-Location common-api-gateway
mvn spring-boot:run
```

Then call:

```powershell
try {
  Invoke-RestMethod http://localhost:8080/api/v1/inventory
} catch {
  $_.ErrorDetails.Message
}
```

Expected result:

- HTTP `503 Service Unavailable`
- JSON message saying maintenance mode is enabled

### Step 12: Optional test for payload limit

Start the gateway with a small payload limit:

```powershell
$env:GATEWAY_MAX_REQUEST_SIZE_BYTES = "32"
Set-Location common-api-gateway
mvn spring-boot:run
```

Then call a write API with a larger JSON body and expect HTTP `413 Payload Too Large`.

## 9. Step-by-step run with Docker Compose

### Step 1: Make sure Docker Desktop is running

### Step 2: From the repository root, build and start everything

```powershell
docker compose up --build
```

### Step 3: Verify the running containers

```powershell
docker compose ps
```

### Step 4: Verify the gateway is reachable

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

### Step 5: Use the same API flow as the local run

All curl or PowerShell requests shown in Section 8 work the same way.

### Step 6: Stop the stack

```powershell
docker compose down
```

## 10. Step-by-step run on Kubernetes

### Step 1: Make sure your Kubernetes cluster is available

Example check:

```powershell
kubectl cluster-info
```

### Step 2: Build container images

Build one image per standalone app:

```powershell
docker build -t auth-service:latest .\\auth-service
docker build -t user-service:latest .\\user-service
docker build -t order-service:latest .\\order-service
docker build -t inventory-service:latest .\\inventory-service
docker build -t common-api-gateway:latest .\\common-api-gateway
```

### Step 3: If needed, load images into your cluster

This depends on the cluster type.

Examples:

- `kind load docker-image ...`
- `minikube image load ...`
- Push the images to your registry if your cluster requires it

### Step 4: Create the namespace

```powershell
kubectl apply -f k8s/namespace.yml
```

### Step 5: Apply environment configuration

```powershell
kubectl apply -f k8s/platform-configmap.yml
kubectl apply -f k8s/platform-secret.yml
```

### Step 6: Deploy backend services

```powershell
kubectl apply -f k8s/auth-service.yml
kubectl apply -f k8s/user-service.yml
kubectl apply -f k8s/order-service.yml
kubectl apply -f k8s/inventory-service.yml
```

### Step 7: Deploy the gateway

```powershell
kubectl apply -f k8s/common-api-gateway.yml
```

### Step 8: Check pods

```powershell
kubectl -n common-api-gateway get pods
```

### Step 9: Check services

```powershell
kubectl -n common-api-gateway get svc
```

### Step 10: Access the gateway

If your cluster supports `LoadBalancer`, use the exposed address.

If not, port-forward the gateway:

```powershell
kubectl -n common-api-gateway port-forward svc/common-api-gateway 8080:8080
```

### Step 11: Test the APIs through the gateway

Use the same requests from Section 8.

## 11. Default ports

| Application | Port |
|---|---|
| common-api-gateway | `8080` |
| user-service | `8081` |
| order-service | `8082` |
| inventory-service | `8083` |
| auth-service | `8084` |

## 12. Main gateway routes

| External path | Method | Downstream service | Downstream path |
|---|---|---|---|
| `/api/v1/auth/login` | `POST` | `auth-service` | `/auth/login` |
| `/api/v1/auth/validate` | `POST` | `auth-service` | `/auth/validate` |
| `/api/v1/users/**` | `GET` | `user-service` | `/users/**` |
| `/api/v1/users/**` | `POST` | `user-service` | `/users/**` |
| `/api/v1/orders/**` | `GET` | `order-service` | `/orders/**` |
| `/api/v1/orders/**` | `POST` | `order-service` | `/orders/**` |
| `/api/v1/inventory/**` | `GET` | `inventory-service` | `/inventory/**` |
| `/api/v1/inventory/reserve` | `POST` | `inventory-service` | `/inventory/reserve` |

## 13. Example curl commands

### 13.1 Public inventory request

```bash
curl http://localhost:8080/api/v1/inventory
```

### 13.2 Login

```bash
curl -X POST http://localhost:8080/api/v1/auth/login ^
  -H "Content-Type: application/json" ^
  -d "{\"username\":\"admin\",\"password\":\"admin123!\"}"
```

### 13.3 Protected users endpoint

```bash
curl http://localhost:8080/api/v1/users ^
  -H "Authorization: Bearer <TOKEN>"
```

### 13.4 Invalid token example

```bash
curl http://localhost:8080/api/v1/users ^
  -H "Authorization: Bearer invalid-token"
```

### 13.5 Rate limit example

```bash
for /L %i in (1,1,6) do curl -X POST http://localhost:8080/api/v1/auth/login -H "Content-Type: application/json" -d "{\"username\":\"user\",\"password\":\"user123!\"}"
```

### 13.6 Fallback example

```bash
curl "http://localhost:8080/api/v1/orders?failMode=timeout" ^
  -H "Authorization: Bearer <TOKEN>"
```

### 13.7 Maintenance mode example

```bash
curl http://localhost:8080/api/v1/inventory
```

If `GATEWAY_MAINTENANCE_MODE=true`, the response is HTTP `503`.

### 13.8 Unsupported media type example

```bash
curl -X POST http://localhost:8080/api/v1/auth/login ^
  -H "Content-Type: text/plain" ^
  -d "username=admin"
```

Expected result: HTTP `415 Unsupported Media Type`.

## 14. How to run tests

### Gateway route test

```powershell
Set-Location common-api-gateway
mvn test
Set-Location ..
```

### Auth flow test

```powershell
Set-Location auth-service
mvn test
Set-Location ..
```

### Service controller test

```powershell
Set-Location user-service
mvn test
Set-Location ..
```

## 15. Important implementation notes

- Correlation IDs are generated by the gateway if missing and passed to downstream services
- Backend services log the correlation ID
- Error payloads are JSON and consistent across the platform
- The rate limiter is intentionally in-memory so the sample runs without Redis
- The gateway can be placed into maintenance mode through configuration only
- Write requests can be validated for JSON content type at the gateway layer
- Oversized write requests can be blocked before they reach downstream services
- Gateway responses now include timing and gateway metadata headers
- Security headers are added by the gateway and can be toggled through config
- The auth service uses demo in-memory users for simplicity
- Backend services use in-memory sample data and are easy to replace with persistent storage later

## 16. Step-by-step guide to add a new service

### Step 1: Create a new standalone Spring Boot project

The new project must contain:

- `pom.xml`
- `src/main/java`
- `src/main/resources/application.yml`
- `Dockerfile`
- `README.md`

### Step 2: Add the service URL to the gateway config

Update `common-api-gateway/src/main/resources/application.yml`:

- Add a new property under `app.services`
- Add `local`, `docker`, and `kubernetes` defaults

### Step 3: Add gateway route definitions

Create one or more route entries under `spring.cloud.gateway.routes`.

### Step 4: Add access rules

Update the gateway security configuration so the new route is public or protected as required.

### Step 5: Add resilience behavior if needed

If the new route needs protection, add:

- Retry
- Circuit breaker
- Rate limiting
- Timeout overrides

### Step 6: Add Docker support

Update `docker-compose.yml` with:

- A new service block
- Container build context
- Any needed environment variables

### Step 7: Add Kubernetes support

Create a Kubernetes manifest with:

- `Deployment`
- `Service`
- Environment variables
- Liveness probe
- Readiness probe

### Step 8: Update documentation

Add the new service to:

- This root `README.md`
- The gateway route table
- Example requests if needed

## 17. Where to look first in the codebase

- Gateway routing and profiles: `common-api-gateway/src/main/resources/application.yml`
- Gateway security: `common-api-gateway/src/main/java/com/example/commonapigateway/config/GatewaySecurityConfig.java`
- Gateway rate limiting: `common-api-gateway/src/main/java/com/example/commonapigateway/filter/LocalRateLimiterGatewayFilterFactory.java`
- Gateway access policy: `common-api-gateway/src/main/java/com/example/commonapigateway/filter/GatewayAccessPolicyGlobalFilter.java`
- Gateway response headers: `common-api-gateway/src/main/java/com/example/commonapigateway/filter/GatewayResponseHeaderGlobalFilter.java`
- Gateway fallback: `common-api-gateway/src/main/java/com/example/commonapigateway/controller/FallbackController.java`
- Auth JWT logic: `auth-service/src/main/java/com/example/authservice/service/JwtTokenService.java`
- Docker orchestration: `docker-compose.yml`
- Kubernetes deployment assets: `k8s/`
