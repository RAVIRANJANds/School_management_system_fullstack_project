# Configuration: what YOU set up

The code is finished. What is left is **your** environment: where MySQL, Redis
and Kafka run, plus the secrets. None of these values are hard-coded. The
backend reads every one of them from **environment variables**
(`backend/src/main/resources/application.yml`).

> If a required variable is missing, the backend refuses to start and names it.
> Example: `Could not resolve placeholder 'DB_URL'`. That is intentional.

---

## 1. Backend environment variables

| Variable | Required | Example | What it is |
|---|---|---|---|
| `DB_URL` | yes | `jdbc:mysql://localhost:3306/school_db` | JDBC URL of an **empty** MySQL 8 database |
| `DB_USERNAME` | yes | `school_app` | MySQL user that owns that database |
| `DB_PASSWORD` | yes | | that user's password |
| `REDIS_HOST` | yes | `localhost` | Redis host |
| `REDIS_PORT` | yes | `6379` | Redis port |
| `REDIS_PASSWORD` | no | | only if your Redis has `requirepass` |
| `KAFKA_BOOTSTRAP_SERVERS` | yes | `localhost:9092` | Kafka broker address(es), comma separated |
| `JWT_SECRET` | yes | | Base64 of at least 32 random bytes. Generate with `openssl rand -base64 48` |
| `ADMIN_USERNAME` / `ADMIN_EMAIL` / `ADMIN_PASSWORD` | first run | `admin` / `admin@school.test` / (8+ chars) | Creates the first ADMIN account on startup if that username doesn't exist yet. You can remove them afterwards. |
| `CORS_ALLOWED_ORIGINS` | no | `http://localhost:5173` | Frontend origin(s), comma separated |
| `JWT_COOKIE_SECURE` | no | `false` | Set `true` when served over HTTPS |
| `SCHOOL_NAME` | no | `Springfield Public School` | Printed on fee receipts |
| `SERVER_PORT` | no | `8080` | HTTP port |
| `SQL_LOG_LEVEL` | no | `DEBUG` | Shows every SQL statement (learning/debugging) |
| `CACHE_LOG_LEVEL` | no | `TRACE` | Shows Redis cache hits and misses |

### Preparing MySQL (once)

Run this as a MySQL admin user and pick your own password:

```sql
CREATE DATABASE school_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'school_app'@'localhost' IDENTIFIED BY 'choose-a-password';
GRANT ALL PRIVILEGES ON school_db.* TO 'school_app'@'localhost';
FLUSH PRIVILEGES;
```

You don't create any tables yourself. **Flyway** builds them on the first start
(`db/migration/V1..V8`). Kafka topics are created by the app too (`KafkaConfig`).

### Three ways to provide the variables

**A. Shell (macOS/Linux)**

```bash
export DB_URL=jdbc:mysql://localhost:3306/school_db
export DB_USERNAME=school_app
export DB_PASSWORD='...'
export REDIS_HOST=localhost REDIS_PORT=6379
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
export JWT_SECRET="$(openssl rand -base64 48)"   # keep the SAME value between restarts, or everyone is logged out
export ADMIN_USERNAME=admin ADMIN_EMAIL=admin@school.test ADMIN_PASSWORD='...'
cd backend && mvn spring-boot:run
```

**B. IntelliJ IDEA:** Run → Edit Configurations → `SchoolManagementApplication`
→ *Environment variables* → paste `DB_URL=...;DB_USERNAME=...;...`

**C. A local profile file (never committed).** Create
`backend/src/main/resources/application-local.yml` (it is in `.gitignore`):

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/school_db
    username: school_app
    password: "..."
  data:
    redis: { host: localhost, port: 6379 }
  kafka:
    bootstrap-servers: localhost:9092
app:
  jwt:
    secret: "paste output of: openssl rand -base64 48"
  bootstrap:
    admin: { username: admin, email: admin@school.test, password: "..." }
```

Then run with `mvn spring-boot:run -Dspring-boot.run.profiles=local`.

---

## 2. Frontend

Copy `frontend/.env.example` to `frontend/.env.local`:

| Variable | Default | Meaning |
|---|---|---|
| `VITE_PROXY_TARGET` | `http://localhost:8080` | Where the Vite dev server forwards `/api` |
| `VITE_API_BASE_URL` | `/api/v1` | API path as seen by the browser |

---

## 3. Docker Compose (everything in containers)

Copy `.env.example` to `.env` in the project root and fill in every blank
value. Compose won't start while one is missing. Then:

```bash
docker compose up -d --build
```

- Frontend: http://localhost:3000. nginx forwards `/api` to the backend.
- Backend / Swagger: http://localhost:8080/swagger-ui.html

---

## 4. Running the tests

```bash
cd backend && mvn test             # 46 tests (3 skip unless TEST_DB_URL is set); no external services needed
cd frontend && npm test            # 22 tests
```

The 3 repository tests in `BookIssueRepositoryTest` run against a real MySQL
database, and only when you provide an **empty, throwaway** one:

```bash
TEST_DB_URL=jdbc:mysql://localhost:3306/school_test TEST_DB_USERNAME=... TEST_DB_PASSWORD=... mvn test
```

Without those variables they are skipped. The Kafka test starts its own
in-memory broker.
