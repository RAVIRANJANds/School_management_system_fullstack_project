# Learning guide

This guide explains how the system is built and why, in the order you'd
naturally explore it.

## 1. Architecture: a modular monolith

One Spring Boot application, organised into layers. Each request flows:

```
HTTP → JwtAuthenticationFilter → Controller → Service (interface + impl) → Repository → MySQL
                                     │              │
                                     │              ├─ Redis (cache)
                                     │              └─ Kafka (events, after commit / via outbox)
                                     └─ GlobalExceptionHandler turns exceptions into JSON errors
```

| Package | Responsibility |
|---|---|
| `controller` | HTTP only: URLs, status codes, `@Valid`, `@PreAuthorize`. No business logic. |
| `service` / `service.impl` | Business rules and `@Transactional` boundaries. Interfaces make mocking in tests easy. |
| `repository` | Spring Data JPA interfaces; custom JPQL with `@Query`. |
| `entity` | JPA classes mapped to tables. All `@ManyToOne` are `LAZY`. |
| `dto.request` / `dto.response` | Java `record`s. Entities never leave the service layer. |
| `mapper` | Static entity → DTO conversion. |
| `security` | JWT creation/validation, filter, `AccessGuard` (ownership checks). |
| `config` | Security, Redis, Kafka, OpenAPI, scheduling, typed `@ConfigurationProperties`. |
| `kafka` | Event records, producer, outbox, consumers. |
| `exception` | Custom exceptions + `GlobalExceptionHandler`. |
| `scheduler` | Nightly jobs (overdue fees, expired tokens). |

## 2. Annotations you will meet most

| Annotation | Meaning |
|---|---|
| `@SpringBootApplication` | Auto-configuration + component scan starting at this package. |
| `@RestController` / `@RequestMapping` | Class handles HTTP and returns JSON; common URL prefix. |
| `@GetMapping` / `@PostMapping` / … | Maps an HTTP method + path to a Java method. |
| `@PathVariable` / `@RequestParam` / `@RequestBody` | Read from URL path / query string / JSON body. |
| `@Valid` + `@NotBlank`, `@Size`, `@Pattern`… | Bean Validation. A failure becomes `400` with `fieldErrors`. |
| `@Service`, `@Repository`, `@Component`, `@Configuration` | Spring creates one instance (a "bean") and injects it where needed. |
| `@RequiredArgsConstructor` (Lombok) | Generates the constructor for `final` fields, i.e. constructor injection. |
| `@Transactional` | All DB work in the method commits together or rolls back together. `readOnly = true` for queries. |
| `@Entity`, `@Table`, `@Column`, `@Id`, `@GeneratedValue` | JPA mapping of a class to a table. |
| `@ManyToOne(fetch = LAZY)` / `@JoinColumn` | Foreign key; loaded only when accessed. |
| `@EntityGraph` | Loads chosen relations in the same query (prevents the N+1 problem). |
| `@Version` | Optimistic locking: concurrent updates of the same row cause a `409` instead of a lost update. |
| `@Lock(PESSIMISTIC_WRITE)` | `SELECT … FOR UPDATE`: used for bus seats so two allocations can't take the last seat. |
| `@Modifying @Query("UPDATE …")` | Bulk/atomic update, e.g. `available_copies = available_copies - 1 WHERE available_copies > 0`. |
| `@PreAuthorize("hasRole('ADMIN')")` | Method-level security; `@accessGuard.isOwnStudent(#id)` lets a student see only their own data. |
| `@Cacheable` / `@CachePut` / `@CacheEvict` | Read from / update / remove Redis cache entries. |
| `@KafkaListener` | Method consumes messages from a topic within a consumer group. |
| `@TransactionalEventListener(phase = AFTER_COMMIT)` | Runs only if the DB transaction committed: events never describe rolled-back data. |
| `@Scheduled(cron = …)` | Runs a method on a timer. |
| `@ConfigurationProperties` | Binds `app.*` settings from `application.yml` into a typed record. |
| `@RestControllerAdvice` / `@ExceptionHandler` | Central place that converts exceptions into the JSON `ErrorResponse`. |

## 3. Security flow

1. `POST /auth/login` checks the BCrypt password and returns an **access token** (JWT, 15 min) in JSON. It also sets an **opaque refresh token** in an `HttpOnly; SameSite=Strict` cookie, so JavaScript can't read it.
2. The React app keeps the access token **in memory only** (`services/tokenStore.ts`) and sends `Authorization: Bearer …`.
3. When a call gets `401`, the Axios interceptor calls `/auth/refresh` once (shared by parallel requests) and retries.
4. Refresh tokens are stored as **SHA-256 hashes** and **rotated** on every refresh. Reusing an old one revokes all of the user's sessions (theft detection).
5. Logout revokes the refresh token and puts the access token's `jti` on a Redis deny-list until it expires.

## 4. Redis caching

| Cache | Key | TTL | Evicted when |
|---|---|---|---|
| `students` | student id | 30 min | update (`@CachePut`), delete (`@CacheEvict`) |
| `books` | book id | 30 min | update, delete, issue, return |
| `classes`, `subjects` | `all` | 1 h | any class/section/subject change |
| `dashboardStats` | `stats` | 5 min | expires on its own |

Keys look like `school:students::1`, and values are JSON. Try it:
`redis-cli KEYS 'school:*'` and `redis-cli GET 'school:students::1'`. Set
`CACHE_LOG_LEVEL=TRACE` to see hits and misses in the log. If Redis is down,
the app keeps working; it just reads from MySQL (`LoggingCacheErrorHandler`).

## 5. Kafka events

| Event | Topic | Published by | How |
|---|---|---|---|
| `STUDENT_REGISTERED` | `school.student.registered` | StudentService | after DB commit |
| `BOOK_ISSUED` | `school.library.book-issued` | LibraryService | after DB commit |
| `BOOK_RETURNED` | `school.library.book-returned` | LibraryService | after DB commit |
| `FEE_PAYMENT_COMPLETED` | `school.fee.payment-completed` | FeeService | **transactional outbox** |

**Why an outbox for payments?** Saving a payment and sending a Kafka message are
two systems; one can fail after the other succeeded. The payment and an
`outbox_events` row are written in **one DB transaction**. `OutboxPublisher`
polls every 5 s, sends pending rows to Kafka and marks them `PUBLISHED`,
retrying up to 10 times. A payment event can never be lost.

Two consumer groups read every topic independently:
- `school-audit-group` → `audit_logs` table
- `school-notification-group` → `notifications` table

Both are **idempotent**: a re-delivered event (same `eventId`) is ignored.
Failed messages are retried 3 times, then sent to `<topic>.DLT` (dead-letter topic).

Watch events live:
```bash
kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic school.fee.payment-completed --from-beginning
```

## 6. Business rules, and where they're enforced

| Rule | Service check | Database guarantee |
|---|---|---|
| Unique admission number / ISBN / codes | `existsBy…` → 409 | UNIQUE index |
| Section capacity | count active students | n/a |
| No copy issued when none available | atomic `UPDATE … WHERE available_copies > 0` | CHECK constraint |
| One active issue per student+book | `existsBy…` | UNIQUE on a generated column |
| Bus not overbooked | `SELECT … FOR UPDATE` on the bus | n/a |
| One active bus per student | `existsBy…` | UNIQUE on a generated column |
| Payment ≤ balance | validation in FeeService | CHECK constraint + `@Version` |
| Attendance once per student per day | upsert | UNIQUE (student_id, date) |

## 7. Debugging tips

| Symptom | Likely cause / fix |
|---|---|
| `Could not resolve placeholder 'DB_URL'` | Environment variable not set. See CONFIGURATION.md. |
| `Access denied for user` | Wrong DB_USERNAME/DB_PASSWORD, or missing GRANT. |
| `Validate failed: Migrations have failed` / schema validation error | The DB isn't empty, or a migration was edited after it ran. Use a fresh database; never edit applied migrations, add `V9__…` instead. |
| Startup hangs on Kafka / `Connection to node -1 could not be established` | Wrong `KAFKA_BOOTSTRAP_SERVERS`, or the broker isn't running. |
| `app.jwt.secret must be a Base64 value of at least 256 bits` | Use `openssl rand -base64 48`. |
| Everyone logged out after restart | `JWT_SECRET` changed between restarts. Keep it fixed. |
| 401 on every call in the browser | Token expired and refresh failed: the cookie is missing. Use the Vite proxy (same origin) and keep `JWT_COOKIE_SECURE=false` on plain http. |
| CORS error | Add your frontend URL to `CORS_ALLOWED_ORIGINS`. |
| 403 | Your role isn't allowed (see `@PreAuthorize` on the controller method). |
| 409 on delete | The record has history (attendance, fees, issues). Set it INACTIVE instead. |
| Outbox rows stay `PENDING` | Kafka unreachable; check `last_error` in `outbox_events`. |
| Want to see SQL | `SQL_LOG_LEVEL=DEBUG` (statements) and `TRACE` on `org.hibernate.orm.jdbc.bind` (parameters). |

Use **Swagger UI** to try endpoints by hand, the **Postman collection** in
`docs/postman/` for whole scenarios, and `docs/sql-verification.sql` to check
what ended up in the database.
