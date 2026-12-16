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
- Spring Web, Validation, Spring Data JPA, Flyway
- PostgreSQL 17 (via Docker Compose)
- springdoc-openapi (Swagger UI)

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

```bash
docker compose up -d
docker compose ps
```

PostgreSQL 17 on localhost:5432, database app, user app,
password app (override with DB_PASSWORD env var).

```bash
./gradlew bootRun
```

Flyway applies migrations from src/main/resources/db/migration/ on startup:

V1__init.sql — schema (tables, keys, indexes, constraints)

V2__seed.sql — test data

V3__fix_seed_typos.sql — fix typos in seed portfolio names

```bash
docker compose down          # keep data
docker compose down -v       # drop data (re-run migrations on next start)
```

## 5. Endpoints

| Method | URL | Description | Success | Errors |
|---|---|---|---|---|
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
curl "http://localhost:8080/api/v1/investors?page=0&size=20"
```

Response:

```json
{"content": [...], "page": 0, "size": 20, "total": 3}
```

`size` is capped at 100 (`spring.data.web.pageable.max-page-size`); a negative `page` falls back to 0.

## 7. Error format

Errors are returned as `ProblemDetail` (RFC 7807), no stack trace:

```json
{
  "type": "about:blank",
  "title": "Resource not found",
  "status": 404,
  "detail": "Investor 42 not found",
  "instance": "/api/v1/investors/42"
}
```

## 8. Business rules

- Cannot create a portfolio for a non-existent investor → 404
- Instrument ticker must be unique (case-insensitive) → 409
- Cannot delete an investor with existing portfolios → 409

## 9. Database schema

- `investors(id, full_name)` — `full_name` not null
- `portfolios(id, investor_id, name, tolerance_band)` — `investor_id` FK → `investors`, `tolerance_band > 0`
- `instruments(id, ticker, name, type)` — `ticker` unique, `type` in (`STOCK`, `BOND`)
- Indexes: `idx_portfolios_investor` (FK), `idx_instruments_type` (search field)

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

## 11. Swagger UI

- http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

## 12. Migrations

Applied migrations are **immutable**. To change the schema — add a new
`V3__*.sql` with a higher number. Do not edit `V1`/`V2`.

## 13. Verifying persistence

Data is stored in PostgreSQL, not in memory:

```bash
# list investors
curl http://localhost:8080/api/v1/investors

# restart the application (Ctrl+C, then ./gradlew bootRun)

# list again — same data, because it is in PostgreSQL
curl http://localhost:8080/api/v1/investors
```