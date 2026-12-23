# Architecture

## System

Two applications that share no code or configuration. The HTTP API is their only contract, so each can be built, deployed and rolled back alone.

```mermaid
flowchart LR
    HR([HR Manager]) --> UI
    subgraph frontend/
        UI[React + TypeScript + Tailwind<br/>static files]
    end
    subgraph backend/
        API[Spring Boot REST API]
        SEED[Seeder<br/>10,000 employees]
    end
    UI -- "JSON over HTTPS<br/>bearer token" --> API
    API --> DB[(PostgreSQL)]
    SEED --> DB
```

| | Frontend | Backend |
|---|---|---|
| Stack | React, Vite, TypeScript, Tailwind, shadcn/ui, TanStack Query | Java 21, Spring Boot, WebFlux on Netty, Spring Data R2DBC, Spring Security, Flyway, Maven Wrapper |
| Settings | `frontend/.env` | `backend/.env`, read by `application.yml` |
| Local container | `frontend/docker-compose.yml` | `backend/docker-compose.yml` (database) |
| Deploys as | Static site | Docker image |
| Knows about the other through | `VITE_API_BASE_URL` | `APP_CORS_ALLOWED_ORIGINS` |

## Backend structure

Packages follow layers. Each layer calls only the ones below it.

```
com.acme.ems
├── controller      HTTP only: paths, status codes, input checks
├── dto             request and response bodies, separate from stored data
├── service         interfaces for each use case
│   ├── impl        their implementations; transactions start here
│   └── rule        one class per salary rule
├── repository      all SQL
├── entity          one record per table
├── model           values and logic that need no framework, such as SalaryHistory
├── enums
├── security        tokens, password hashing, who is signed in
├── config          Spring setup and typed settings
├── exception       errors and how they become responses
├── monitoring      counts unexpected errors for the check from outside
├── startup         creates the HR Manager; loads sample employees
└── util
```

Patterns are used where they remove a real problem:

| Pattern | Where | Why |
|---|---|---|
| Strategy | `service/rule` | A new salary rule is a new class; existing ones stay untouched |
| Repository | `repository` | Services never see SQL |
| Interface and implementation | `service`, `service/impl` | Controllers depend on what a service does, not how |
| Value objects | `SalaryHistory`, `EmploymentPeriod` | Date rules live in one place and are tested without Spring |

## Handling requests without blocking

The API runs on Spring WebFlux and Netty. A few threads serve every request and never wait: while a query runs, the thread does other work. Queries use R2DBC, the non-blocking counterpart of JDBC.

- **Password hashing** is slow on purpose, so it runs on a separate thread pool.
- **Flyway** needs JDBC. It runs once at startup, before requests are accepted. Both drivers read the same `SPRING_DATASOURCE_URL`.
- **Tests run with BlockHound**, which fails a request that blocks one of the serving threads.
- **Salary changes lock the employee's row**, so two simultaneous changes cannot both pass the rules.
- **Lost connections** are replaced without failing the request, for example after a database restart.

## Website structure

```
src
├── pages        one file per screen
├── components   shared pieces: table, pagination, layout, footer
│   ├── person   what can be done for one employee: raise, correct, leave
│   └── ui       buttons, dialogs, menus and other basics
└── lib          API calls, validation, salary calculations; no layout
```

- **Filters, sorting and the page number live in the address**, so a view can be bookmarked.
- **Below 768 pixels** tables become cards, the navigation moves into a menu and filters into a dialog.
- **A raise can be typed as a percentage or an amount.** The website works out the other one, and the API receives only the amount, so the stored salary is exactly what was shown.

## Data model

```mermaid
erDiagram
    EMPLOYEE ||--o{ SALARY_RECORD : has
    EXCHANGE_RATE ||--o{ SALARY_RECORD : converts
    EMPLOYEE {
        bigint id PK
        varchar employee_code UK
        varchar full_name
        varchar email UK
        varchar country_code
        varchar department
        varchar job_title
        varchar level
        date hire_date
        date termination_date "null while active"
    }
    SALARY_RECORD {
        bigint id PK
        bigint employee_id FK
        numeric annual_amount
        varchar currency FK
        date effective_date
        varchar reason
        varchar created_by
        timestamptz created_at
    }
    USER_ACCOUNT {
        bigint id PK
        varchar username UK
        varchar full_name
        varchar password_hash
        varchar role "ADMIN or USER"
        varchar status "PENDING, ACTIVE or REVOKED"
    }
    EXCHANGE_RATE {
        varchar currency PK
        numeric rate_to_usd
        date as_of
    }
```

**Current salary** is the record with the latest `effective_date` that is not in the future; the higher `id` wins a tie. This one rule covers three cases:

- A raise is a new record.
- A scheduled raise is a new record with a future date.
- A typo is fixed by a new record on the same date with reason `CORRECTION`, leaving the mistake visible.

Only a correction may share a date with an existing entry. A second raise on the same date is rejected, because it would silently replace the first.

Money is `NUMERIC` in the database and `BigDecimal` in Java, never floating point. "Today" comes from an injected `Clock`, so date rules can be tested.

## API

All paths start with `/api`. Everything except health, status, registration and login requires a token. `GET /status` returns only the number of unexpected errors in the last hour.

| Method and path | Purpose |
|---|---|
| `POST /auth/register` | Ask for an account |
| `POST /auth/login` | Exchange credentials for a token, if approved |
| `GET /users` · `PUT /users/{id}/access` | List accounts, give or remove access; HR Manager only |
| `GET /employees` | Search, filter, sort, page |
| `POST /employees` | Add an employee with a starting salary |
| `GET /employees/{id}` · `PUT /employees/{id}` | Read or edit a record, including marking a leaver |
| `GET /employees/{id}/salaries` · `POST /employees/{id}/salaries` | Read history or add a change |
| `GET /employees/export` | Excel file of everyone who matches the directory's filters |
| `GET /profile`, `PUT /profile` | The signed-in person's own account; only the name can be changed |
| `GET /insights/summary` | Payroll, headcount, and median, lowest and highest pay by country, department and level; 12-month trend; latest changes |
| `GET /insights/payroll` | Payroll on days between two dates, at most 10 years apart; the last 12 months by default |
| `GET /insights/roles` | Lowest, median and highest pay for each title and level in one country, in local currency |
| `GET /insights/outliers` | People more than 20% from their peer median, by page; filters for country, department and side |
| `GET /insights/unchanged` | People with no change in 18 months, by page; filters for country and department |
| `GET /reference` | Values for filters and forms |

Errors use the standard `application/problem+json` format, with field-level messages for validation failures.

## Recording a raise

```mermaid
sequenceDiagram
    actor HR as HR Manager
    participant UI
    participant API
    participant DB
    HR->>UI: Enter amount, date, reason
    UI->>API: POST /employees/42/salaries
    API->>DB: Lock employee, read history
    API->>API: Check amount, date, employment
    alt invalid
        API-->>UI: 400 with field messages
    else valid
        API->>DB: Insert salary_record
        API-->>UI: 201 updated history
        UI->>API: Refetch employee and insights
    end
```

## Security

- Registering creates a waiting account. Only the HR Manager can approve it.
- The HR Manager's own account comes from environment variables at startup, and cannot be locked out from the screen.
- Passwords are stored as BCrypt hashes. A failed login does not reveal whether the account exists.
- Every request except health, status, registration and login needs a token. Its signature (HS256), expiry, issuer and audience are all checked.
- The account is looked up on every request, so removing access works at once, even for a token already issued.
- **Not covered:** login attempts are not limited. A public deployment with real data would need that first.
- `.env` files are ignored by git; only `.env.example` is committed.
- CORS allows only the configured frontend origin.
- Salary amounts are never written to logs.
- The Excel export stores names as text, so one that starts with `=` is never run as a formula.
- All seeded people are synthetic.
