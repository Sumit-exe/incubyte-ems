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
| Dashboard | 500 ms | 64 ms | **884 ms** |
| Insights: pay by role, one country | 500 ms | 35 ms | 354 ms |
| Insights: far from peers | 500 ms | 88 ms | **851 ms** |
| Insights: no change in 18 months | 500 ms | 51 ms | 433 ms |
| Seeding from empty | 30 s | about 3 s | |
| Payroll for another period | 500 ms | 57 ms | 419 ms |
| Excel export, everyone | 3 s | 368 ms | |

Each figure comes from one run of 100 requests for one user, or 300 for twenty. The export was run 30 times. The dashboard, insights and export were measured later than the rest, over an unencrypted connection. The live site is slower: free hosting has a fraction of the CPU, and queries cross a network.

## Queries

Times are from `EXPLAIN ANALYZE`, inside the database.

| Query | Before | After | Change |
|---|---|---|---|
| First page by name | 1.4 ms | 0.1 ms | Index in display order |
| First page by hire date | 1.2 ms | 0.03 ms | Index in display order |
| Count of search matches | 8.0 ms | 0.3 ms | Trigram index |
| Dashboard totals | | 31 ms | One pass for overall, country and department; pay by level was added later |
| Payroll trend | 200 ms | 82 ms | Adds up changes in one pass instead of comparing every salary with every date |

- **Peer medians are worked out once per request.** Left to choose, PostgreSQL could repeat them for every person after a few runs, and the list then took minutes. `MATERIALIZED` prevents that, and a test forces the unfavourable plan.
- **No query may run longer than 30 seconds.** There are only five connections, so a few endless queries would stop the whole site.
- **Pay is looked up only for the 25 people on the page**, after they have been chosen.
- **Code and email are checked in one query**, using their unique indexes.
- **Independent queries run at the same time**, such as a page and its total.
- **Seeding** sends each table's rows as arrays in one statement.

The trigram index takes about 5 MB and makes adding an employee slightly slower, which is a good trade when searches far outnumber hires.

## Accepted for now

- **Twenty people opening the dashboard, or the list of people far from their peers, at the same moment wait longer than the target.** Both read everyone's current pay. The product has one main user, so no cache was added.
- **At 0.1 CPU, as on free hosting, a full export took 7 to 8 seconds.** That was measured with the earlier CSV file. The button says it is working.
- **One or two letters scan the table** (8 ms), because a trigram index needs three.
- **Deep pages use `OFFSET`.** The last page sorts everyone, in about 10 ms.
- **The dashboard is computed on request.** It is always current, with no cache to invalidate.
