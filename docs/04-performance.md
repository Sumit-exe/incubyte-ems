# Performance

The numbers below are **targets, not measurements**. Measured results will be added here once the software runs with seeded data.

## Expected size

| Data | Rows |
|---|---|
| Employees | 10,000 |
| Salary records | about 30,000 (roughly 3 each) |
| Concurrent users | 1 to a few |

This is small for PostgreSQL. The risk is not volume but careless access: loading every row, or running one query per employee.

## Targets

Server response time at the 95th percentile, with the full seed on a developer laptop.

| Operation | Target |
|---|---|
| Directory page, any filter | 200 ms |
| Employee with history | 100 ms |
| Each insight | 500 ms |
| CSV export, all employees | 3 s |
| Seeding from empty | 30 s |

## Approach

| Risk | Response |
|---|---|
| Sending 10,000 rows to the browser | Page on the server: 25 rows by default, 100 at most |
| One salary query per listed employee | Fetch employees and current salaries in one query; a test asserts the query count |
| Slow "current salary" lookup | Index on `salary_record (employee_id, effective_date DESC, id DESC)` |
| Slow filters | Indexes on country and department, kept only if query plans use them |
| Request on every keystroke | Wait 300 ms after typing stops |
| Export filling memory | Stream rows to the response |
| Slow seeding | JDBC batch inserts in one transaction |

## Accepted for now

- **Contains-search scans the table.** `ILIKE '%term%'` cannot use an ordinary index, but scanning 10,000 rows should be well within target. A trigram index is the next step.
- **Deep pages use `OFFSET`.** The last page skips under 10,000 rows, and users filter rather than page that far.
- **Insights are computed on request.** They are always current, with no cache to invalidate.

## How we will check

1. Run `EXPLAIN ANALYZE` on the directory and insight queries with the full seed.
2. Time each endpoint over repeated requests and record the 95th percentile here.
3. Add an index or stored value only where a target is missed.
