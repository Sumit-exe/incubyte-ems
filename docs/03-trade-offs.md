# Trade-offs

Each entry gives the choice, what it costs, and what would change our mind.

### React rather than Angular
**Decided: React.** The brief reads "ReactJS or NextJS. Angular for Java", which may mean Java candidates are expected to use Angular. We chose React knowing this; the company has not been asked to confirm.
**Cost:** a possible mismatch with the reviewer's expectation.
**Revisit if:** the company confirms Angular is required. The backend and API would not change.

### PostgreSQL rather than SQLite
Median pay is central to the product, and PostgreSQL computes it natively with `percentile_cont`. It also has true decimal types, and its data survives redeploys of the backend container.
**Cost:** a database server to run locally and host.
**Revisit if:** the product became a single-machine tool.

### Reactive rather than one thread per request
**Decided: WebFlux on Netty with R2DBC**, as a deliberate technical choice. A small server can keep many requests open while the database works, and the dashboard runs its queries at the same time.
**Cost:** code is harder to read and debug, there is no JPA, and one blocking call can stall everyone, so tests check for that. With one to a few users, ordinary Spring MVC with virtual threads would perform as well and be simpler.
**Revisit if:** the team maintaining this is not used to reactive code.

### Packages by layer rather than by feature
Controllers, services and repositories are where most Spring developers expect them.
**Cost:** a change to one feature touches several packages.
**Revisit if:** the number of features makes the layers hard to navigate.

### Append-only salary history rather than a salary column
"How did they get there?" cannot be answered if raises overwrite the old value.
**Cost:** every read of current pay must find the latest effective record.
**Revisit if:** that lookup misses its performance target; then store the current record's id on the employee.

### Fixed exchange rates rather than live ones
Totals change only when pay changes, and tests stay deterministic.
**Cost:** USD totals drift from the market, so the rate date is always shown.
**Revisit if:** Finance needs figures at a specific month's rate; then keep rates by date.

### SQL aggregates rather than calculating in Java
The database returns a handful of rows instead of sending 10,000 to the application.
**Cost:** these queries need tests against real PostgreSQL, which are slower than unit tests.

### Bearer token rather than a session cookie
The two apps deploy to different domains, where browsers increasingly block cross-site cookies.
**Cost:** JavaScript can read the token. It lasts 8 hours and lives in `sessionStorage`, so it survives a refresh and is gone when the tab closes.
**Revisit if:** both apps share a parent domain; then an HTTP-only cookie is better.

### Open registration with approval
People can ask for an account themselves, and nothing is visible until the HR Manager approves them. The alternatives were one shared login, which hides who changed what, and open sign-up, which would expose every salary to anyone who found the site.
**Cost:** the HR Manager is not notified by email; a count appears in the menu.
**Revisit if:** the company has single sign-on.

### A demo login on the sign-in page
Reviewers can sign in as the HR Manager with one click, without waiting for an approval.
**Cost:** anyone who finds the site can change its data. That is acceptable only because every person in it is made up.
**Before real use:** remove the panel (`frontend/src/lib/demo.ts`) and change `APP_HR_PASSWORD`.

### Marking people as left rather than deleting them
Payroll history has to survive someone leaving, and a delete button invites accidents. A last day can be cleared again.
**Cost:** a person added by mistake stays in the directory as having left.

### Vite rather than Next.js
Every screen sits behind a login, so server rendering and SEO bring nothing. Static files are also the simplest thing to deploy independently.
**Cost:** a slightly slower first load.

### Render and Neon rather than one provider
Render runs both apps from a config file in each folder. Its free PostgreSQL expires 30 days after creation, which could end the demo during review, so the database is on Neon.
**Cost:** two accounts, and a free API that sleeps when idle and is slow to wake (see [deployment](07-deployment.md)).
**Revisit if:** the wait hurts the review; a paid instance removes it without code changes.

### Managed PostgreSQL rather than PostgreSQL in the API's container
Render does not run docker-compose, so the database would have to share the API's container. Free services lose local files on every restart and deploy, which would erase salary changes.
**Cost:** queries cross the network, and the first one after a quiet spell waits for Neon to wake.
**Revisit if:** we move to a server with a persistent disk, where docker-compose would work.

### Not used: cache, message queue, microservices, search engine
10,000 employees and one user do not need them. Each would add something to run and explain without improving an answer the user gets.
