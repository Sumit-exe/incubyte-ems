# Deployment

```mermaid
flowchart LR
    PUSH[git push] --> CI[GitHub Actions<br/>tests for the changed folder]
    CI -- pass --> WEB[Render static site<br/>frontend/]
    CI -- pass --> API[Render Docker service<br/>backend/]
    WEB -- HTTPS --> API --> DB[(Neon PostgreSQL)]
```

Each app has its own Render Blueprint (`frontend/render.yaml`, `backend/render.yaml`) and its own test workflow. A push that changes one folder tests and deploys only that app, and a failing test blocks the deploy. Database migrations run when the API starts.

## First-time setup

**1. Database.** In Neon, create a project in AWS US East 1 (Virginia), the area `backend/render.yaml` uses. To use another area, change both; neither can be moved later. Copy the connection details with connection pooling turned **off**, because migrations need a direct connection.

**2. API.** In Render, choose New → Blueprint, select the repository and set the Blueprint Path to `backend/render.yaml`. Fill in:

| Variable | Value |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<neon-host>/<database>?sslmode=require` (no user or password in it) |
| `POSTGRES_USER`, `POSTGRES_PASSWORD` | From Neon |
| `APP_CORS_ALLOWED_ORIGINS` | `https://acme-ems-web.onrender.com` |

Check that `https://<api-address>/api/health` shows `UP`.

**3. Website.** Create a second Blueprint with the path `frontend/render.yaml`. Set `VITE_API_BASE_URL` to `https://<api-address>/api`.

**4. Match the addresses.** Render adds a suffix when a name is taken. If the website's address is not the one entered in step 2, correct `APP_CORS_ALLOWED_ORIGINS` on the API. It must have no trailing slash.

The site should now say "Connected".

**5. Staying awake** needs no setup. Render stops a free service after 15 minutes without outside traffic, so the API requests its own public address every 5 minutes. Render provides that address as `RENDER_EXTERNAL_URL`; without it, as on a developer's computer, nothing is sent. The log says "Keeping the API awake" at startup.

- It uses `/api/health/liveness`, which does not query the database, so Neon can still sleep.
- It cannot wake an API that has already stopped. The check below does that within about half an hour.
- One always-on service fits Render's 750 free hours a month; two do not.

## Alerts

The [Live site](../.github/workflows/live-site.yml) workflow checks the site every 30 minutes and needs no setup. It opens a GitHub issue, assigned to the repository owner, when:

- the website does not open;
- the API or its database is down;
- the API had an unexpected error in the last hour. The details are in its Render log.

There is one issue per incident, and it closes by itself on recovery. GitHub emails the owner if email notifications are on.

- **The addresses** are in the workflow file. Change them if the site moves.
- **It is not instant.** GitHub can start scheduled runs late, and pauses them after 60 days without activity in the repository.
- **It wakes the database.** That is why it does not run more often: Neon's free compute hours are limited.
- **The count starts again** when the API restarts.

## Signing in

The HR Manager signs in with `APP_HR_USERNAME` and `APP_HR_PASSWORD` from the API's Environment page in Render. Changing the password there changes the login at the next start.

The sign-in page shows these as a demo account, so they must match `frontend/src/lib/demo.ts`. If they differ, the demo button says the password is not correct.

Changing `APP_JWT_SECRET` signs everyone out. So did the move to the reactive API, because it no longer accepts tokens issued before it.

## Loading sample employees

Set `APP_SEED_ON_START` to `true` in the API's Environment page and let it restart. It loads 10,000 synthetic employees if the employee table is empty, and skips otherwise. Set it back to `false` afterwards.

## Later changes

- **New setting:** Render ignores new `sync: false` variables on an existing Blueprint. Add them in the service's Environment page too.
- **New API address:** redeploy the website, because the address is built into it.
- **Undo a release:** use Rollback in Render. This does not undo a database migration, so migrations should keep working with the previous version.

## Limits of free hosting

- The API can still stop, for example when Render restarts it or the free hours run out. The website explains the wait and keeps retrying for five minutes.
- Startup was measured locally with 512 MB of memory and 0.1 CPU, Render's advertised free size. It took 124 seconds at first, 87 after adding a class-data archive to the image, and 56 after the move to the reactive stack. Render adds its own wake-up time. These are single runs, not averages.
- For a review or demo, open the site a few minutes early, or move the API to a paid instance that does not sleep.
