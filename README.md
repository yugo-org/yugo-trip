# yugo-trip

Tap-in / tap-out trips and fare settlement for Yugo.

![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 3.5](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?logo=redis&logoColor=white)
![License: MIT](https://img.shields.io/badge/License-MIT-green)

`yugo-trip` records passenger journeys. A conductor scans a passenger's QR code or offline ticket to open a trip and scans again to close it; the service then gets the fare from [yugo-route](https://github.com/yugo-org/yugo-route) and settles it through [yugo-wallet](https://github.com/yugo-org/yugo-wallet). It also manages vehicles, operator assignments and vehicle runs.

[Yugo overview](https://github.com/yugo-org) · [Architecture](https://github.com/yugo-org#architecture) · [Run the platform](https://github.com/yugo-org/yugo-infra)

## Architecture

```mermaid
flowchart LR
    C[Conductor / client app] --> T[yugo-trip]
    T -->|validate token and user| A[yugo-auth]
    T -->|verify QR, ticket, device| K[yugo-token]
    T -->|stops and fares| R[yugo-route]
    T -->|deduct, settle hold, ledger| W[yugo-wallet]
    T --> DB[(PostgreSQL)]
```

## Features

- Single `/tap` endpoint that toggles a trip open or closed; a repeated scan of the same code returns the same result
- Fare on tap-out, with a free transfer window and a rolling 24-hour fare cap
- Offline ticket (hold) settlement, plus batch sync for trips recorded while the conductor device was offline
- Scheduled closing of expired and abandoned trips
- Vehicle, operator assignment and vehicle-run management with role checks

## Tech stack

Java 21, Spring Boot 3.5, Spring Cloud (Eureka, OpenFeign), Spring Data JPA, Flyway, PostgreSQL, Redis, ShedLock, springdoc-openapi.

## Getting started

### Prerequisites

- JDK 21 and Maven (for `yugo-commons`)
- PostgreSQL with PostGIS, and Redis
- `yugo-auth`, `yugo-token`, `yugo-route`, `yugo-wallet` and `yugo-eureka` for end-to-end flows

### Configuration

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://.../yugodb?currentSchema=yugo_trip,public` (see config) | JDBC URL |
| `DB_USERNAME` | required | Database user |
| `DB_PASSWORD` | required | Database password |
| `INTERNAL_SECRET` | required | Shared secret for service-to-service calls |
| `REDIS_HOST / REDIS_PORT` | `yugo-redis` / `6379` | Redis |
| `AUTH_SERVICE_HOST / AUTH_SERVICE_PORT` | `yugo-auth` / `8081` | Auth service |
| `WALLET_SERVICE_HOST / WALLET_SERVICE_PORT` | `yugo-wallet` / `8082` | Wallet service |
| `TOKEN_SERVICE_HOST / TOKEN_SERVICE_PORT` | `yugo-token` / `8084` | Token service |
| `ROUTE_SERVICE_HOST / ROUTE_SERVICE_PORT` | `yugo-route` / `8086` | Route service |
| `DAILY_CAP_NPR` | `150` | Fare cap per rolling 24 hours |
| `TRANSFER_WINDOW_MINUTES` | `30` | Free transfer window |
| `MAX_JOURNEY_HOURS` | `3` | Age at which an open trip counts as abandoned |
| `EUREKA_HOST` | `yugo-eureka` | Eureka host |
| `EUREKA_USER / EUREKA_PASSWORD` | set your own | Eureka credentials |

### Run

```bash
git clone https://github.com/yugo-org/yugo-commons
git clone https://github.com/yugo-org/yugo-trip
(cd yugo-commons && mvn install -DskipTests)
cd yugo-trip
./mvnw spring-boot:run
```

The service listens on port `8083`; Swagger UI is at `/docs`.

The Dockerfile expects the parent directory as build context, with `yugo-commons` and `yugo-trip` side by side:

```bash
docker build -f yugo-trip/Dockerfile -t yugo-trip .
```

## API

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/v1/trips/tap` | Crew scan: tap in or out |
| POST | `/api/v1/trips/start`, `/api/v1/trips/{tripId}/end` | Start or end a trip explicitly |
| POST | `/api/v1/trips/batch` | Sync offline trips |
| GET | `/api/v1/trips`, `/api/v1/trips/{tripId}` | Trip history and detail |
| GET | `/api/v1/trips/by-ticket/{holdId}` | Rides paid by one ticket |
| GET/POST/PATCH/DELETE | `/api/v1/vehicles` | Vehicles |
| POST/GET | `/api/v1/vehicle-trips` | Start, end and list vehicle runs |
| POST/GET | `/api/v1/operator-assignments` | Operator to vehicle assignments |

## Project layout

```
src/main/java/com/yugo/trip/
  controller/  service/  client/   # REST, business logic, Feign clients
  entity/  repository/  dto/
  config/  security/
src/main/resources/
  application.properties
  db/migration/
```

## Part of Yugo

Yugo is a smart public transit platform for Kathmandu: NFC/QR fare payment and live bus tracking. See all repositories at [github.com/yugo-org](https://github.com/yugo-org).

## License

[MIT](LICENSE)
