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
| Dashboard | 500 ms | 75 ms | **896 ms** |
| Seeding from empty | 30 s | about 3 s | |
| CSV export, everyone | 3 s | 398 ms | |

Each figure comes from one run of 100 requests for one user, or 300 for twenty. The export was run 30 times. The dashboard and export were measured later than the rest, over an unencrypted connection. The live site is slower: free hosting has a fraction of the CPU, and queries cross a network.

## Queries

Times are from `EXPLAIN ANALYZE`, inside the database.

| Query | Before | After | Change |
|---|---|---|---|
| First page by name | 1.4 ms | 0.1 ms | Index in display order |
| First page by hire date | 1.2 ms | 0.03 ms | Index in display order |
| Count of search matches | 8.0 ms | 0.3 ms | Trigram index |
| Dashboard totals | | 31 ms | One pass for overall, country and department; pay by level was added later |
| Payroll trend | 200 ms | 82 ms | Adds up changes in one pass instead of comparing every salary with 13 dates |

- **Pay is looked up only for the 25 people on the page**, after they have been chosen.
- **Code and email are checked in one query**, using their unique indexes.
- **Independent queries run at the same time**, such as a page and its total.
- **Seeding** sends each table's rows as arrays in one statement.

The trigram index takes about 5 MB and makes adding an employee slightly slower, which is a good trade when searches far outnumber hires.

## Accepted for now

- **Twenty people opening the dashboard at the same moment wait longer than the target.** The trend and the figures by level made it heavier. The product has one main user, so no cache was added.
- **At 0.1 CPU, as on free hosting, a full export took 7 to 8 seconds.** The button says it is working.
- **One or two letters scan the table** (8 ms), because a trigram index needs three.
- **Deep pages use `OFFSET`.** The last page sorts everyone, in about 10 ms.
- **The dashboard is computed on request.** It is always current, with no cache to invalidate.
