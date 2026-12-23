# Delivery plan

Each step leaves something working and ends in one or more small commits. Tests are committed with the behaviour they cover.

| # | Step | Status |
|---|---|---|
| 1 | Planning documents and folder setup | Done |
| 2 | Backend scaffold, database schema, health check | Done |
| 3 | Salary rules: current pay, future dates, corrections | Done |
| 4 | Deployment | Done |
| 5 | Registration, approval and login | Done |
| 6 | Employees and salary changes: API and screens | Done |
| 7 | Landing page and dashboard | Done |
| 8 | Seed script: 10,000 employees with history | Written, not yet run |
| 9 | Insights: pay by role, outliers, long-unchanged salaries | |
| 10 | CSV export | |
| 11 | Measure performance and fix what misses target | |
| 12 | README, demo video, final check of the live site | |

Deployment came before the features, so every step reaches the live site. The seed script moved after the screens, so the basic flows could be seen working first.

If time runs short, cut from the end of step 10 backwards. Steps 11 and 12 stay.

## Testing

| Level | Covers | Tools |
|---|---|---|
| Unit | Salary rules, currency conversion, validation, seed determinism | JUnit, AssertJ; no Spring, no database |
| Web | Status codes, error format, access control | MockMvc |
| Database | Median, outlier, stale and filter queries | Testcontainers with PostgreSQL |
| UI | Forms, filters, loading, empty and error states | Vitest, Testing Library |

`mvnw test` runs the fast unit and web tests; `mvnw verify` adds the database tests. Fixed dates and a fixed random seed keep results repeatable.

## Seed data

- A fixed random seed produces the same people every time.
- Salaries follow country, title and level, so medians look believable.
- A known number of outliers and long-unchanged salaries are planted, so the attention lists have something to find and tests can check the count.
- Seeding is off by default. `APP_SEED_ON_START=true` turns it on, and it still loads nothing unless the employee table is empty.
- Everyone is loaded in one transaction, so a failure leaves nothing half-loaded.

## Use of AI

AI drafts plans, code and tests; a person decides scope and reviews each commit. Significant prompts, and suggestions that were rejected and why, go in `docs/06-ai-usage.md` as the work happens.

## Open decisions

| Decision | Current assumption |
|---|---|
| CSV import in v1 | Left out |
