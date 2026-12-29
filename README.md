# Target Portfolio and Rebalancing Service

## What the system does

A retail investor sets a target allocation across asset classes
(e.g. 60% equities / 30% fixed income) and an acceptable
tolerance band (e.g. ±5 percentage points). The system tracks current
positions using streaming quotes, calculates the portfolio value and the
drift from the target weights, where drift = actual weight − target weight
in percentage points, evaluated per asset class. When the deviation exceeds
the tolerance band, the service generates a rebalancing proposal (advisory,
not automatic execution) taking transaction costs into account and sends a
notification to the investor.

---

## Tech stack

- Java 21
- Spring Boot 4.x
- Gradle
- Spring Web, Validation, Spring Data JPA, Flyway, Actuator
- Spring Security 7 (JWT, HS256, BCrypt), Spring Cache
- Apache Kafka 4 (KRaft, no ZooKeeper), Spring for Apache Kafka
- PostgreSQL 17, Redis 7 (via Docker Compose)
- springdoc-openapi (Swagger UI)
- JUnit 5, Mockito, Testcontainers
- Nginx (load balancer), Docker, Docker Compose

---

## 1. Entities

| Entity | Description |
|---|---|
| `Investor` | Investor — the owner of portfolios. |
| `Portfolio` | Portfolio — the investor's "basket" of assets. |
| `TargetAllocation` | Target allocation by asset class / instrument. |
| `Instrument` | Financial instrument: stock, bond. |
| `Position` | Current position: how many units of an instrument are held in the portfolio. |
| `Quote` | Instrument quote — the current market price. |
| `RebalanceProposal` | Rebalancing proposal with calculated costs. |

---

## 2. Asynchronous operations

Implemented: a `PortfolioCreated` event goes through Kafka and becomes a notification (see 4f). Planned:

- **Portfolio value and drift recalculation**: on every quote update, recalculates the value and deviations.
- **Rebalancing proposal generation**: when the deviation exceeds the corridor, sends a notification to the investor.
- **Periodic metric recalculation**: return, volatility recalculated on a schedule.

---

## 3. Frequently read data (cache)

| Data |
|---|
| Instrument catalog with the latest quotes |
| Instrument card (quote history, metadata) |
| Portfolio dashboard (value, return, allocation, drift) |

---

## 4. Starting the application

### 4.1 Everything in Docker (one command)

Requires only Docker. The app runs with the `prod` profile, where the JWT secret has no default:
create a `.env` file next to `compose.yaml` once (it is in `.gitignore`, never commit it).

```bash
# Linux / macOS / Git Bash
echo "JWT_SECRET=$(openssl rand -hex 32)" > .env
```

```powershell
# Windows PowerShell
"JWT_SECRET=$([guid]::NewGuid().ToString('N'))$([guid]::NewGuid().ToString('N'))" | Out-File -Encoding ascii .env
```

```bash
docker compose up --build
```

Builds the app image (two-stage Dockerfile: JDK build → JRE run), starts PostgreSQL 17, Redis 7 and Kafka 4,
waits for their healthchecks, then starts three copies of the app with the `prod` profile and Nginx in front of them.

Add the domain to the hosts file once (Windows: `C:\Windows\System32\drivers\etc\hosts`, open the editor as administrator;
Linux / macOS: `/etc/hosts`):

```
127.0.0.1 portfolio.local
```

- Swagger UI: http://portfolio.local/swagger-ui.html
- Health: http://portfolio.local/actuator/health

The copies need some time to start; until then Nginx answers 502.
Port 80 is the only one open to the outside. Ports 5432, 6379 and 9092 are bound to `127.0.0.1` for running the app from an IDE.
The examples below use `localhost:8080` (app started from Gradle); with everything in Docker use `portfolio.local` instead.

Without `JWT_SECRET` (or if it is shorter than 32 characters) the app refuses to start.

Database password: `DB_PASSWORD` env var (default `app`).

```bash
docker compose down          # keep data
docker compose down -v       # drop data (re-run migrations on next start)
```

### 4.2 Local development (app from Gradle, everything else in Docker)

```bash
docker compose up -d postgres redis kafka
./gradlew bootRun            # profile dev is the default
```

Flyway applies migrations from src/main/resources/db/migration/ on startup:

V1__init.sql — schema (tables, keys, indexes, constraints)

V2__seed.sql — test data

V3__fix_seed_typos.sql — fix typos in seed portfolio names

V4__users.sql — users (`app_users`)

V5__investor_owner.sql — investor owner (`investors.owner_id`)

V6__notifications.sql — notifications created from Kafka events

## 4a. Profiles and configuration

| Profile | File | Purpose |
|---|---|---|
| (common) | `application.yml` | settings shared by all profiles |
| `dev` (default) | `application-dev.yml` | localhost DB, Redis and Kafka, SQL logging, training JWT secret |
| `test` | `src/test/resources/application-test.yml` | tests (DB, Redis and Kafka from Testcontainers) |
| `prod` | `application-prod.yml` | everything from environment variables |

Profile is chosen with `SPRING_PROFILES_ACTIVE` (e.g. `prod`). In `prod` the DB is configured only via
`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, Redis via
`SPRING_DATA_REDIS_HOST`, Kafka via `SPRING_KAFKA_BOOTSTRAP_SERVERS`, the JWT key via `JWT_SECRET` (no defaults).

Custom settings (`@ConfigurationProperties`, classes `PaginationProperties`, `JwtProperties`):

```yaml
app:
  pagination:
    default-size: 20
    max-size: 100
  jwt:
    secret: ${JWT_SECRET}   # at least 32 characters
    ttl: 1h                 # token lifetime
```

## 4b. Actuator

Exposed endpoints: `health` (open to everyone; includes DB and Redis checks), `info`, `metrics` (both require a token); all others are closed.

```bash
curl http://localhost:8080/actuator/health   # {"status":"UP"}
```

If the database or Redis is stopped, status becomes `DOWN`.

## 4c. Tests

```bash
./gradlew build
```

- Unit tests of services (JUnit 5 + Mockito): `src/test/.../service/*ServiceTest`.
- Integration tests (`*IT`) run the real app against real PostgreSQL, Redis and Kafka via Testcontainers — **Docker must be running**.
- `SecurityIT` — 401 / 403 / 204 on the same endpoint, registration, login, access to own data only; `CacheIT` — JSON in Redis, TTL, eviction; `KafkaIT` — created portfolio → notification in the database, repeated event → one notification.
- CI: GitHub Actions (`.github/workflows/ci.yml`) runs `./gradlew build` on every push.

## 4d. Authentication and roles

Register, log in, call the API with the token:

```bash
curl -X POST localhost:8080/api/v1/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"ann@example.com","password":"secret123"}'

TOKEN=$(curl -s -X POST localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"ann@example.com","password":"secret123"}' | jq -r .accessToken)

curl -H "Authorization: Bearer $TOKEN" localhost:8080/api/v1/me/portfolios
```

In Swagger UI: call `POST /auth/login`, copy `accessToken`, paste it into **Authorize**.

New users always get the role `USER`. To make an administrator, run this and **log in again**
(the role is stored inside the token):

```bash
docker compose exec postgres psql -U app -c "update app_users set role='ADMIN' where email='ann@example.com'"
```

| Access | Endpoints |
|---|---|
| Open | `POST /api/v1/auth/register`, `POST /api/v1/auth/login`, `GET /api/v1/instruments/**`, `/actuator/health`, Swagger UI |
| Any valid token | `POST` / `PATCH` instruments, everything under `/api/v1/me`; `GET` / `POST` / `PATCH` investors and portfolios — **own data only** |
| `ADMIN` only | every `DELETE /api/**`, `GET /api/v1/admin/stats`; sees and edits all investors and portfolios |

- The owner of an investor is the user who created it (`investors.owner_id`), taken from the token, never from the body.
  Portfolios belong to the owner of their investor.
- Seed investors from `V2` have no owner, so only `ADMIN` sees them.
- No token or an invalid one → 401; a valid token without the right → 403.
- The token is valid for 1 hour.

## 4e. Cache

| What | Redis key | Format | TTL | Evicted by |
|---|---|---|---|---|
| Instrument card, `GET /api/v1/instruments/{id}` | `instruments::{id}` | JSON (`InstrumentResponse` DTO) | 10 min | `PATCH` and `DELETE` of this instrument |

Lists, investors and portfolios are not cached (the last two are personal data).

```bash
curl localhost:8080/api/v1/instruments/1                       # SQL select in the log
curl localhost:8080/api/v1/instruments/1                       # no SQL: served from Redis
docker compose exec redis redis-cli get instruments::1         # readable JSON
docker compose exec redis redis-cli ttl instruments::1         # seconds left, up to 600
```

## 4f. Events (Kafka)

```
POST /portfolios ─► INSERT + COMMIT ─► topic portfolio-events ─► NotificationListener ─► table notifications
                                                                     │ 3 failed attempts
                                                                     └─► topic portfolio-events.DLT
```

- **Event.** `PortfolioCreated` is a separate `record` (package `events`) with its own `eventId` and `occurredAt`.
  It is published by `POST /portfolios` and `POST /investors/with-portfolio`.
- **Key** = investor id: all events of one investor go to one partition and keep their order.
- **Topics** are created by `NewTopic` beans (`KafkaConfig`): `portfolio-events` and `portfolio-events.DLT`, 3 partitions each.
- **Sent only after commit** (`@TransactionalEventListener(AFTER_COMMIT)`): if the transaction rolls back, there is no message.
- **Duplicates.** Kafka delivers at least once, so the listener checks `existsByEventId`, and `event_id` is unique in the database.
- **Failures.** 3 attempts, 1 second apart, then the message goes to `portfolio-events.DLT`.
  For the demo the listener always fails for users with an email like `...@fail.test`.
- The user reads own notifications with `GET /api/v1/me/notifications`; the email is taken from the JWT.

In Git Bash on Windows put `MSYS_NO_PATHCONV=1` before these commands, otherwise it changes the `/opt/...` path. PowerShell needs nothing.

```bash
# topic and its partitions
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic portfolio-events

# messages with keys (Ctrl+C to stop)
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic portfolio-events --from-beginning --property print.key=true

# failed messages
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic portfolio-events.DLT --from-beginning

# consumer group and its lag (LAG = messages not processed yet)
docker compose exec kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group notifications
```

**What happens if Kafka is stopped** (`docker compose stop kafka`, then create a portfolio):

- the portfolio is saved and the client gets 201 (possibly after a pause of up to 5 seconds, `max.block.ms`);
- the log shows `Event <eventId> was not sent to Kafka` within about 10 seconds;
- **the event is lost**: the notification will not appear even after Kafka is started again, because nobody resends it.

The fix is the Transactional Outbox pattern (not implemented here): the event is written to an `outbox` table in the same
transaction as the portfolio, and a scheduled job sends the unsent rows to Kafka and marks them as sent.

## 4g. Nginx and load balancing

```
Browser / curl ── 1. IP of portfolio.local? ──► hosts file (127.0.0.1)
      │
      │ 2. HTTP :80
      ▼
    Nginx  (least_conn, X-Forwarded-*)
      │ 3. picks a copy
      ├──────────────┬──────────────┐
      ▼              ▼              ▼
  app1:8080      app2:8080      app3:8080      no state in memory
      └──────────────┼──────────────┘
                     │ 4. shared data and events
      ┌──────────────┼──────────────┐
      ▼              ▼              ▼
 PostgreSQL        Redis          Kafka
```

- **Copies keep no state**: the user is in the JWT, data in PostgreSQL, cache in Redis, events in Kafka.
  All copies share one `JWT_SECRET`, so a token issued by one copy is accepted by the others.
- **Algorithm: `least_conn`.** The request goes to the copy with the fewest active connections. Requests differ in cost
  (login with BCrypt is slow, a cached instrument is fast), so this is fairer than plain round robin.
  When the numbers are equal, copies are used in turn.
- **Failures.** After 3 errors a copy is skipped for 10 seconds (`max_fails`, `fail_timeout`); the failed request goes to the next copy
  (`proxy_next_upstream`). `POST` is not repeated if it was already sent: the first copy may have saved the data,
  and a repeat would create a duplicate.
- **`forward-headers-strategy: framework`** makes Spring read `X-Forwarded-*`, so `Location` in a 201 response contains
  `portfolio.local`, not the internal address.
- **Flyway** is started by all three copies at once; it takes a lock in PostgreSQL, so only one copy applies the migrations.

### Checks

Git Bash / Linux / macOS:

```bash
# 1. which copies answer
for i in $(seq 1 9); do
  curl -s -o /dev/null -D - http://portfolio.local/api/v1/instruments | grep -i x-upstream
done

# 2. one copy is down: all answers are 200, only two addresses are left
docker compose stop app2
for i in $(seq 1 9); do
  curl -s -o /dev/null -w "%{http_code}\n" -D - http://portfolio.local/api/v1/instruments | grep -iE "x-upstream|^200"
done
docker compose start app2

# 3. one token is accepted by all copies
curl -s -X POST http://portfolio.local/api/v1/auth/register -H 'Content-Type: application/json' -d '{"email":"lab7@example.com","password":"secret123"}'
TOKEN=$(curl -s -X POST http://portfolio.local/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"lab7@example.com","password":"secret123"}' | sed 's/.*"accessToken":"\([^"]*\)".*/\1/')
for i in $(seq 1 9); do
  curl -s -o /dev/null -D - -H "Authorization: Bearer $TOKEN" http://portfolio.local/api/v1/me/portfolios | grep -iE "^HTTP|x-upstream"
done

# 4. Location contains the domain
curl -s -o /dev/null -D - -X POST http://portfolio.local/api/v1/investors -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"fullName":"Ann Lee"}' | grep -i location

# 5. how the copies share Kafka partitions
MSYS_NO_PATHCONV=1 docker compose exec kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group notifications
```

| Check | Expected | Actual |
|---|---|---|
| 1. Balancing | three different addresses in `X-Upstream` | TODO |
| 2. `app2` stopped | nine 200 answers, two addresses | TODO |
| 3. One token | 200 from all three addresses | TODO |
| 4. `Location` | `http://portfolio.local/api/v1/investors/{id}` | TODO |
| 5. Consumer group | three `CONSUMER-ID`, one partition each | TODO |

The topic has 3 partitions and the group `notifications` has 3 consumers (one per copy), so each copy reads one partition.
If a copy stops, Kafka gives its partition to one of the remaining copies. A fourth copy would get no partition.

### DNS of a real domain: `itmo.ru`

Answers of Google Public DNS (`https://dns.google/resolve?name=itmo.ru&type=...`), October 2026:

| Record | Value | TTL, s | Meaning |
|---|---|---|---|
| `A itmo.ru` | `51.250.120.146` | 3286 | IPv4 address of the site; the number is what is left of the TTL in the resolver's cache |
| `NS itmo.ru` | `ns`, `ns2`, `ns3`, `ns5` `.itmo.ru` | 7200 | servers that store the records of this domain |
| `MX itmo.ru` | `10 emx.mail.ru` | 7200 | server that accepts mail for `@itmo.ru`; 10 is the priority (lower goes first) |
| `A www.itmo.ru` | `51.250.116.144` | 7200 | `www` has its own `A` record, so there is no `CNAME` (alias to another name) |

TTL is how long a resolver may keep the answer in its cache. Repeat: `nslookup -type=A itmo.ru` (also `NS`, `MX`).

**Why `curl http://portfolio.local` works and `nslookup portfolio.local` does not.** `curl` asks the operating system for the address,
and the system looks into the hosts file first. `nslookup` skips the hosts file and asks a DNS server directly,
and no DNS server knows the name `portfolio.local`.

## 5. Endpoints

In addition to the errors listed, protected endpoints return 401 without a token and 403 without the right (see 4d).

| Method | URL | Description | Success | Errors |
|---|---|---|---|---|
| POST | `/api/v1/auth/register` | create a user with role `USER` | 201 | 400, 409 |
| POST | `/api/v1/auth/login` | get a JWT | 200 | 400, 401 |
| GET | `/api/v1/me/portfolios?page=0&size=20` | portfolios of the current user | 200 | — |
| GET | `/api/v1/me/notifications?page=0&size=20` | notifications of the current user | 200 | — |
| GET | `/api/v1/admin/stats` | record counts (`ADMIN`) | 200 | — |
| GET | `/api/v1/investors?page=0&size=20` | list investors (paginated) | 200 | — |
| GET | `/api/v1/investors/{id}` | investor by id | 200 | 404 |
| POST | `/api/v1/investors` | create investor | 201 + Location | 400 |
| POST | `/api/v1/investors/with-portfolio` | create investor and first portfolio in one transaction | 201 + Location | 400 |
| PATCH | `/api/v1/investors/{id}` | update investor | 200 | 400, 404 |
| DELETE | `/api/v1/investors/{id}` | delete investor | 204 | 404, 409 |
| GET | `/api/v1/portfolios?page=0&size=20&investorId=1` | list portfolios (paginated, optional `investorId` filter) | 200 | 404 |
| GET | `/api/v1/portfolios/{id}` | portfolio by id | 200 | 404 |
| POST | `/api/v1/portfolios` | create portfolio | 201 + Location | 400, 404 |
| PATCH | `/api/v1/portfolios/{id}` | update portfolio | 200 | 400, 404 |
| DELETE | `/api/v1/portfolios/{id}` | delete portfolio | 204 | 404 |
| GET | `/api/v1/instruments?page=0&size=20&type=BOND` | list instruments (paginated, optional `type` filter) | 200 | 400 |
| GET | `/api/v1/instruments/{id}` | instrument by id | 200 | 404 |
| POST | `/api/v1/instruments` | create instrument | 201 + Location | 400, 409 |
| PATCH | `/api/v1/instruments/{id}` | update instrument | 200 | 400, 404, 409 |
| DELETE | `/api/v1/instruments/{id}` | delete instrument | 204 | 404 |

## 6. Pagination

List endpoints support `page` and `size`:

```bash
curl "http://localhost:8080/api/v1/instruments?page=0&size=20"
```

Response:

```json
{"content": [...], "page": 0, "size": 20, "total": 3}
```

`size` is capped by `app.pagination.max-size` (100), default is `app.pagination.default-size` (20); a negative `page` falls back to 0.

Sorting: `sort=name,desc` (direction is optional, default is ascending). An unknown or malformed sort field → 400.

## 7. Error format

Errors are returned as `ProblemDetail` (RFC 7807), no stack trace:

```json
{
  "title": "Resource not found",
  "status": 404,
  "detail": "Investor 42 not found"
}
```

## 8. Business rules

- Cannot create a portfolio for a non-existent investor → 404
- Instrument ticker must be unique (case-insensitive) → 409
- Cannot delete an investor with existing portfolios → 409
- User email must be unique (case-insensitive) → 409
- Someone else's investor or portfolio → 403

## 9. Database schema

- `app_users(id, email, password_hash, role)` — `email` unique, `role` in (`USER`, `ADMIN`), password stored only as a BCrypt hash
- `investors(id, full_name, owner_id)` — `full_name` not null, `owner_id` FK → `app_users` (nullable)
- `portfolios(id, investor_id, name, tolerance_band)` — `investor_id` FK → `investors`, `tolerance_band > 0`
- `instruments(id, ticker, name, type)` — `ticker` unique, `type` in (`STOCK`, `BOND`)
- `notifications(id, event_id, recipient, text, created_at)` — `event_id` unique (protection from duplicate events)
- Indexes: `idx_notifications_recipient` (search field), `idx_portfolios_investor` (FK), `idx_investors_owner` (FK), `idx_instruments_type` (search field)

Schema is created **only** by Flyway; `spring.jpa.hibernate.ddl-auto=validate`.

## 10. Implementation notes

- Layered architecture: `controller → service → repository`.
- All dependencies injected via **constructor**; fields are `final`; no field-level `@Autowired`.
- Repositories are Spring Data JPA interfaces (`JpaRepository`).
- `@Transactional` on write methods, `@Transactional(readOnly = true)` on reads.
- Updates use **dirty checking** (no explicit `save()` required inside a transaction).
- DTOs are `record`; domain entities are **not** exposed via the API.
- `spring.jpa.open-in-view=false`.
- `POST /investors/with-portfolio` writes to two tables in one `@Transactional` method: if either insert fails, both are rolled back.
- `DataIntegrityViolationException` (e.g. concurrent insert of the same ticker) → 409.
- SQL parameter logging (`org.hibernate.orm.jdbc.bind`) is off even in `dev`: it would print password hashes.
- Cache writes and evictions run after the transaction commits (`transactionAware`).
- No Kafka calls inside a database transaction; send errors are logged with `eventId`.

## 11. Swagger UI

- http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

## 12. Migrations

Applied migrations are **immutable**. To change the schema — add a new
`V7__*.sql` with a higher number. Do not edit `V1`–`V6`.

## 13. Verifying persistence

Data is stored in PostgreSQL, not in memory:

```bash
# list instruments
curl http://localhost:8080/api/v1/instruments

# restart the application (Ctrl+C, then ./gradlew bootRun)

# list again — same data, because it is in PostgreSQL
curl http://localhost:8080/api/v1/instruments
```