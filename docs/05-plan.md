# Delivery plan

Each step leaves something working and ends in one or more small commits. Tests are committed with the behaviour they cover.

| # | Step | Working result |
|---|---|---|
| 1 | Planning documents and folder setup | Reviewable plan |
| 2 | Backend scaffold, database schema, health check | API starts and connects to PostgreSQL |
| 3 | Salary rules: current pay, future dates, corrections | Core logic, fully unit-tested |
| 4 | Seed script | 10,000 employees with history |
| 5 | Login | API closed to anonymous requests |
| 6 | Employee and salary endpoints | Directory and history over HTTP |
| 7 | Frontend scaffold, login, directory | User can find anyone |
| 8 | Employee page, add, edit, record a raise | Spreadsheet upkeep replaced |
| 9 | Insights: API, then screens | Five questions answered |
| 10 | CSV export | Data can leave the system |
| 11 | Measure performance and fix what misses target | Real numbers in the performance document |
| 12 | README, demo video, final check of the live site | Ready to submit |

Deployment was set up straight after step 3, ahead of the features, so every later step reaches the live site. Step 12 keeps the README, demo video and final check.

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
- Seeding runs only when the employee table is empty.

## Use of AI

AI drafts plans, code and tests; a person decides scope and reviews each commit. Significant prompts, and suggestions that were rejected and why, go in `docs/06-ai-usage.md` as the work happens.

## Open decisions

| Decision | Current assumption |
|---|---|
| CSV import in v1 | Left out |
