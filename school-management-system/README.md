# School Management System

A full-stack enterprise-style learning project:
**Java 21 · Spring Boot 3.5 · MySQL 8 · Redis · Kafka · React 19 + TypeScript · Docker**

| Module | What it does |
|---|---|
| Auth | JWT access token (15 min, kept in memory) + rotating refresh token in an HttpOnly cookie; logout revokes tokens (Redis deny-list) |
| Students | CRUD, search/filter/sort/paging, section capacity check, optional student login, Redis cache, `STUDENT_REGISTERED` event |
| Teachers | CRUD, subject/section assignments, weekly timetable with clash detection |
| Classes & subjects | Classes, sections, subjects, class-subject mapping (cached) |
| Attendance | Daily register for students and teachers (re-saving updates the day), history, monthly % report |
| Library | Catalogue, issue/return, max 3 active books, 14-day loan, fine per late day, `BOOK_ISSUED` / `BOOK_RETURNED` events |
| Transport | Drivers, routes, buses, seat allocation without overbooking (row lock) |
| Fees | Fee structures, bulk generation, partial payments, receipts, overdue job, `FEE_PAYMENT_COMPLETED` via **transactional outbox** |
| Dashboard | Statistics (Redis, 5 min), Kafka-built notifications and audit log |

Roles: `ADMIN`, `TEACHER`, `STUDENT`, `LIBRARIAN`, `TRANSPORT_MANAGER`.

```
school-management-system/
├── backend/                 Spring Boot API (see docs/LEARNING-GUIDE.md for the package tour)
├── frontend/                React + TypeScript (Vite)
├── docs/
│   ├── LEARNING-GUIDE.md    architecture, annotations explained, Redis/Kafka flows, debugging
│   ├── sql-verification.sql queries to check the data the app wrote
│   └── postman/             Postman collection (56 requests, run top to bottom)
├── docker-compose.yml       MySQL + Redis + Kafka + backend + frontend
├── .env.example             values YOU fill in for Docker
└── CONFIGURATION.md         ← start here: every setting you need to provide
```

## Quick start (local, without Docker)

Prerequisites: JDK 21, Maven 3.9+, Node 22+, plus running MySQL 8, Redis and Kafka.

1. **Configure.** Follow [CONFIGURATION.md](CONFIGURATION.md): create the database and set the environment variables (DB, Redis, Kafka, JWT secret, first admin).
2. **Backend**
   ```bash
   cd backend
   mvn spring-boot:run
   ```
   - Swagger UI: http://localhost:8080/swagger-ui.html (click **Authorize** and paste the `accessToken` from `/auth/login`)
   - Health: http://localhost:8080/actuator/health
3. **Frontend**
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   Then open http://localhost:5173 and log in with the admin you configured.

## Quick start (Docker)

```bash
cp .env.example .env        # then fill in every blank value
docker compose up -d --build
```
Open http://localhost:3000.

## Suggested first walkthrough (as ADMIN)

1. **Users**: create a librarian and a transport manager.
2. **Classes & Subjects**: create *Grade 5* and section *A*, add subject *Mathematics*, and assign it to the class.
3. **Teachers**: add a teacher (with a login). In the class page, assign them to section A and add timetable slots.
4. **Students**: register a student with a login, then watch **Audit Log**: a `STUDENT_REGISTERED` row appears (Kafka).
5. **Fees**: create a fee structure, generate fees for the class, record a partial payment, and print the receipt.
6. Log in as the **librarian**: add a book, then issue and return it. Log in as the **transport manager**: driver, route, bus, allocation.
7. Log in as the **student**: My Portal shows fees (pay online with the simulated gateway), attendance, books and bus.

## Tests

```bash
cd backend && mvn test      # unit, web/security, cache, embedded-Kafka tests
cd frontend && npm test     # Vitest + React Testing Library
```

## Useful commands

```bash
mvn -q compile                       # compile only
mvn package -DskipTests              # build backend/target/school-management-1.0.0.jar
java -jar target/school-management-1.0.0.jar
npm run build                        # frontend production build -> frontend/dist
npm run typecheck                    # TypeScript check only
```
