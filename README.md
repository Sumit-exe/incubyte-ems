# ACME Salary Management

A web application that replaces ACME's salary spreadsheets. The HR Manager can look up any of 10,000 employees, hire people, give raises, correct mistakes, and see what the organization spends on pay.

**Live:** [website](https://acme-ems-web.onrender.com) · [API health](https://acme-ems-api.onrender.com/api/health)

The API runs on free hosting, which stops idle services. It visits its own address every five minutes to stay awake. After a restart the first visit can still take a few minutes; the page says so while it waits.

## What it does

- **Accounts.** Anyone can ask for an account. Nothing is visible until the HR Manager approves it.
- **Directory.** Search, filter, sort and page through everyone, on a phone or a desktop.
- **Hire, raise, correct, leave.** A raise can be a percentage or an amount, and can be scheduled. Salary history is never overwritten: a correction leaves the mistake visible.
- **Excel export.** Everyone who matches the current filters, with real dates and amounts.
- **Dashboard.** Payroll and its trend over any period, median pay, headcount, and who joined or left, by country, department and level, in US dollars.
- **Profile.** Your own account and what it lets you do, with a name you can change.
- **Insights.** Typical pay for each role and level in a country, people paid more than 20% from their peers, and people with no salary change in 18 months.
- **Light and dark mode.** Follows the device until someone chooses.

## Built with

| | |
|---|---|
| Website | React, TypeScript, Vite, Tailwind CSS, TanStack Query |
| API | Java 21, Spring Boot WebFlux on Netty, R2DBC, Spring Security with JWT |
| Database | PostgreSQL 18, migrated by Flyway |
| Hosting | Render and Neon |

`frontend/` and `backend/` share nothing but the HTTP API, so each has its own settings, tests and deployment.

## Run it locally

You need only Docker. In the project folder:

```sh
docker compose up --build
```

The first start takes a few minutes. Then open http://localhost:5180 and choose **Sign in with the demo account**. 10,000 synthetic employees are loaded shortly after the first start.

`Ctrl+C` stops it. `docker compose down -v` also **deletes its data**. If port 8080 or 5180 is in use, set `API_PORT` or `WEB_PORT` first and build again.

## Develop it locally

This way changes to the code show up faster. You also need Java 21 and Node.js 24. Use three terminals, each starting in the project folder. Stop the command above first, because both use the same ports.

**1. Database**

```sh
cd backend
cp .env.example .env
docker compose up -d
```

**2. API**, at http://localhost:8080

```sh
cd backend
./mvnw spring-boot:run
```

In Windows PowerShell, use `.\mvnw spring-boot:run`.

**3. Website**, at http://localhost:5180

```sh
cd frontend
cp .env.example .env
npm install
npm run dev
```

Choose **Sign in with the demo account** on the sign-in page. It works while `APP_HR_USERNAME` and `APP_HR_PASSWORD` in `backend/.env` are the ones from `.env.example`.

**Sample data.** Set `APP_SEED_ON_START=true` in `backend/.env` before starting the API. It adds 10,000 synthetic employees with salary histories if there are none yet.

### If something does not start

| Problem | Fix |
|---|---|
| Port 5433 is in use | Change `POSTGRES_PORT` and the port in `SPRING_DATASOURCE_URL` in `backend/.env` |
| "The server cannot be reached" | Check that http://localhost:8080/api/health shows `UP`, and open the website at port 5180: the API accepts no other address |
| Password authentication failed | The database keeps the password it was first created with. `docker compose down -v` starts over and **deletes its data** |

## Tests

```sh
cd backend && ./mvnw verify     # needs Docker, for a real PostgreSQL
cd frontend && npm test
```

## Documentation

| Document | Answers |
|---|---|
| [Requirements](docs/01-requirements.md) | Who it is for, what is in and what was left out |
| [Architecture](docs/02-architecture.md) | How it is built, the data model, the API |
| [Trade-offs](docs/03-trade-offs.md) | What was chosen, what it costs, what would change our mind |
| [Performance](docs/04-performance.md) | Measured response times and query plans |
| [Plan](docs/05-plan.md) | Steps, testing and status |
| [Use of AI](docs/06-ai-usage.md) | Prompts, decisions and corrections |
| [Deployment](docs/07-deployment.md) | Setting up Render and Neon |
| [Next steps](docs/08-next-steps.md) | What is missing, in order of value |

## Author

Sumit Sharma · [LinkedIn](https://www.linkedin.com/in/sumitsharma2710/)
