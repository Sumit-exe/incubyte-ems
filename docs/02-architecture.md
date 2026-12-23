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
| Stack | React, Vite, TypeScript, Tailwind, shadcn/ui, TanStack Query, Recharts | Java 21, Spring Boot, Maven Wrapper, Spring Data JPA, Flyway |
| Settings | `frontend/.env` | `backend/.env`, read by `application.yml` |
| Local container | `frontend/docker-compose.yml` | `backend/docker-compose.yml` (database) |
| Deploys as | Static site | Docker image |
| Knows about the other through | `VITE_API_BASE_URL` | `APP_CORS_ALLOWED_ORIGINS` |

## Backend structure

Packages follow features, not technical layers, so one feature can be read in one place.

```
com.acme.ems
├── employee    directory, record, CSV export
├── salary      history, "current salary" rule
├── insights    dashboard figures; attention lists to come
├── reference   countries, currencies, departments, levels
├── seed        generates and loads synthetic employees
├── account     registration, approval, login, token checks
└── common      error format, clock
```

Within a feature, the controller handles HTTP, the service holds rules, and the repository holds SQL. Insights bypass JPA entities and use SQL directly, because they return aggregates rather than objects.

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

All paths start with `/api`. Everything except health, registration and login requires a token. Rows marked *planned* do not exist yet.

| Method and path | Purpose |
|---|---|
| `POST /auth/register` | Ask for an account |
| `POST /auth/login` | Exchange credentials for a token, if approved |
| `GET /users` · `PUT /users/{id}/access` | List accounts, give or remove access; HR Manager only |
| `GET /employees` | Search, filter, sort, page |
| `POST /employees` | Add an employee with a starting salary |
| `GET /employees/{id}` · `PUT /employees/{id}` | Read or edit a record, including marking a leaver |
| `GET /employees/{id}/salaries` · `POST /employees/{id}/salaries` | Read history or add a change |
| `GET /employees/export` | *Planned.* CSV using the directory's filters |
| `GET /insights/summary` | Payroll, median, headcount, by country and department, latest changes |
| `GET /insights/roles` | *Planned.* Local-currency pay by country, title and level |
| `GET /insights/outliers` | *Planned.* People more than 20% from their peer median |
| `GET /insights/stale` | *Planned.* People with no change in 18 months |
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
    API->>API: Validate amount, date, employee is active
    alt invalid
        API-->>UI: 400 with field messages
    else valid
        API->>DB: Insert salary_record
        API-->>UI: 201 new record
        UI->>API: Refetch employee and insights
    end
```

## Security

- Registering creates a waiting account. Only the HR Manager can approve it.
- The HR Manager's own account comes from environment variables at startup, and cannot be locked out from the screen.
- Passwords are stored as BCrypt hashes. A failed login does not reveal whether the account exists.
- The account is looked up on every request, so removing access works at once, even for a token already issued.
- **Not covered:** login attempts are not limited. A public deployment with real data would need that first.
- `.env` files are ignored by git; only `.env.example` is committed.
- CORS allows only the configured frontend origin.
- Salary amounts are never written to logs.
- Planned with CSV export: cells starting with `=`, `+`, `-` or `@` are escaped so Excel does not run them as formulas.
- All seeded people are synthetic.
