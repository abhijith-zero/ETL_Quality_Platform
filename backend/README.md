# Quality Platform — Backend

Spring Boot REST API for the ETL data validation platform. Manages test suites, rules, and data source connections, and orchestrates validation runs against external databases.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.3 |
| Database | PostgreSQL (metadata store) |
| ORM | Spring Data JPA / Hibernate 6 |
| Migrations | Flyway |
| Batch Processing | Spring Batch |
| Diff Engine | DuckDB (embedded OLAP) |
| Report Storage | AWS S3 |
| Build Tool | Maven |

---

## Project Structure

```
src/main/java/com/abhizero/qualityplatform/
├── QualityPlatformApplication.java   # Entry point
├── config/
│   ├── AsyncConfig.java              # Background thread pool for async suite execution
│   └── DataSourceFactory.java        # Builds HikariCP pools dynamically from DB config
├── controller/                       # REST endpoints (UI + Jenkins trigger)
├── dto/                              # API request/response shapes
├── engine/
│   ├── ReconEngine.java              # Track 1: aggregate reconciliation
│   └── DiffEngine.java               # Track 2: row-by-row diff via DuckDB
├── entity/                           # JPA-mapped DB tables
├── enums/                            # Typed constants for status/type columns
├── repository/                       # Spring Data JPA interfaces
└── service/                          # Business logic layer
```

---

## Dual-Track Validation Engine

**Track 1 — High-Level Reconciliation (`HIGH_LEVEL_RECON`)**
Runs aggregate SQL (COUNT, SUM, MIN, MAX) on each data source and compares the scalar results. Lightweight — only numbers travel over the network. Results stored directly in the `summary_metrics` JSONB column.

**Track 2 — Row-by-Row Diff (`MULTI_SOURCE_DIFF`)**
Streams data in chunks from multiple databases into an embedded DuckDB instance, runs the diff SQL locally, and writes mismatched rows to S3 as a CSV report. Only the S3 path is stored in the database.

---

## Prerequisites

- Java 21
- Maven 3.9+
- PostgreSQL 15+ running locally
- AWS credentials configured (for S3 report upload)

---

## Database Setup

Create the database before starting the application. Flyway will apply the schema automatically on first run.

```sql
CREATE DATABASE quality_platform;
```

---

## Configuration

Edit `src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/quality_platform
    username: your_username
    password: your_password
```

---

## Running the Application

```bash
mvn spring-boot:run
```

The API will be available at `http://localhost:8080`.

---

## Key API Endpoints

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/v1/validation/run/{suiteId}` | Trigger a validation suite (used by Jenkins) |
| `GET` | `/api/v1/validation/status/{executionId}` | Poll execution status |
| `GET` | `/api/v1/validation/results/{executionId}` | Fetch test results |
| `GET` | `/api/v1/datasources` | List all data sources |
| `POST` | `/api/v1/datasources` | Register a new data source |
| `GET` | `/api/v1/suites` | List all test suites |
| `POST` | `/api/v1/suites` | Create a test suite |
| `GET` | `/api/v1/suites/{suiteId}/rules` | List rules in a suite |
| `POST` | `/api/v1/suites/{suiteId}/rules` | Add a rule to a suite |

---

## Related Modules

- `TestDbConfigAndScripts/` — CLI tool for seeding and resetting test databases used as validation targets
