# Performance

Measured with the full seed: 10,000 employees and 35,828 salary entries.

## Results

Time seen by the client, as 95th percentile. The production image ran on a developer laptop with 512 MB of memory and PostgreSQL 18 beside it, over an encrypted connection.

| Operation | Target | 1 user | 20 at once |
|---|---|---|---|
| Directory, first page | 200 ms | 17 ms | 93 ms |
| Directory, search by name | 200 ms | 14 ms | 58 ms |
| Directory, three filters | 200 ms | 15 ms | 56 ms |
| Directory, last page | 200 ms | 19 ms | 126 ms |
| Employee | 100 ms | 9 ms | 24 ms |
| Salary history | 100 ms | 7 ms | 40 ms |
| Dashboard | 500 ms | 52 ms | 264 ms |
| Seeding from empty | 30 s | about 3 s | |
| CSV export | 3 s | not built yet | |

Each figure comes from one run of 100 requests for one user, or 300 for twenty. The live site is slower: free hosting has a fraction of the CPU, and queries cross a network.

## Queries

Times are from `EXPLAIN ANALYZE`, inside the database.

| Query | Before | After | Change |
|---|---|---|---|
| First page by name | 1.4 ms | 0.1 ms | Index in display order |
| First page by hire date | 1.2 ms | 0.03 ms | Index in display order |
| Count of search matches | 8.0 ms | 0.3 ms | Trigram index |
| Dashboard totals | | 31 ms | One pass for overall, country and department |

- **Pay is looked up only for the 25 people on the page**, after they have been chosen.
- **Code and email are checked in one query**, using their unique indexes.
- **Independent queries run at the same time**, such as a page and its total.
- **Seeding** sends each table's rows as arrays in one statement.

The trigram index takes about 5 MB and makes adding an employee slightly slower, which is a good trade when searches far outnumber hires.

## Accepted for now

- **One or two letters scan the table** (8 ms), because a trigram index needs three.
- **Deep pages use `OFFSET`.** The last page sorts everyone, in about 10 ms.
- **The dashboard is computed on request.** It is always current, with no cache to invalidate.
