# Patient Management System: Microservices

## Architecture

```
POST /patients
     │
     ▼
patient-service (4000) ── saves patient to Postgres (transaction)
     │  ── gRPC ───────────► billing-service (REST 4001, gRPC 9001)   synchronous
     │  ── after commit: Kafka topic "patient" (protobuf PatientEvent)   asynchronous
     │            ├──────────► analytics-service (4002)       consumer group "analytics-service"
     │            └──────────► notification-service (4003)    consumer group "notification-service"

auth-service (4005): POST /login -> JWT, GET /validate (Bearer token); own Postgres database
```

| Service | Port(s) | Role |
|---|---|---|
| patient-service | 4000 | REST CRUD for patients, gRPC client, Kafka producer |
| billing-service | 4001 / 9001 (gRPC) | gRPC server, creates billing accounts (stub) |
| analytics-service | 4002 | Kafka consumer, analytics processing |
| notification-service | 4003 | Kafka consumer, builds patient notifications |
| auth-service | 4005 | Spring Security + JWT login and validation |
| kafka | 9094 (host) / 9092 (containers) | Single-node KRaft broker |
| patient-service-db / auth-service-db | 5001 / 5002 | PostgreSQL |

Communication rules: use **gRPC** when the caller needs the answer now (billing),
use **Kafka** for events other services react to later (analytics, notifications).
If a consumer is down, events wait in Kafka and are processed when it returns.

## Run everything

```
docker compose up --build
```

Each service runs either in Docker or from the IDE, never both (the ports clash).
To run one from the IDE: `docker stop <service>`. IDE-run services connect to
Kafka at `localhost:9094` and billing at `localhost:9001` by default.

## Try it

- `api-requests/auth-service/login.http`: log in as `testuser@test.com` / `password123`
- `api-requests/auth-service/validate.http`: validate the returned token
- Create a patient, then `docker compose logs -f analytics-service notification-service`

## Failure handling

- Billing down or slow (5 s deadline): patient creation returns 503 and the patient is rolled back.
- Consumers: invalid events go straight to `patient.DLT`, other failures are retried 3 times first.
- Duplicate events (Kafka delivers at least once) are ignored by patient id and event type.

## Notes

- The JWT signing key defaults to a development-only value. Set `JWT_SECRET` (Base64, 32+ bytes) anywhere real.
- Spring Boot 4 manages a newer gRPC than the `net.devh` starter supports, so `billing-service` and
  `patient-service` pin `grpc-bom` 1.69.0 in their poms.
- Not built yet: API gateway (routing and JWT check) and integration tests.
