# ClaimFlow

ClaimFlow is an insurance claims workflow built with Java 17, Spring Boot, React, TypeScript, and MySQL/H2. Policyholders submit claims and follow decisions; adjusters review claims, record payout decisions, and maintain an audit trail.

## Architecture

- Spring MVC controllers use request/response DTOs, Bean Validation, service-layer rules, and a shared JSON error response.
- JWT authentication is stateless. `POLICYHOLDER` users can access only their own claims; `ADJUSTER` and `ADMIN` users can review claims.
- Claim status follows `SUBMITTED → UNDER_REVIEW → APPROVED / PARTIALLY_APPROVED / REJECTED`; approved claims can move to `PAID`. Invalid transitions return `409 Conflict`.
- The server assigns policy terms by claim type: AUTO ($500 deductible / $25,000 limit), HEALTH ($250 / $50,000), PROPERTY ($1,000 / $100,000). Payout is capped at `max(0, min(claim amount - deductible, coverage limit))`. Partial approval requires an explicit payout no higher than that cap.
- Duplicate policy number + incident date + claim type submissions return `409`; a database unique index also protects concurrent requests. Every submission and adjuster status change is written to the claim audit log.
- `POST /claims/triage` checks policy and incident details plus required documents: AUTO (police report, repair estimate, photos), HEALTH (itemized bill, medical record), PROPERTY (photos, repair estimate, proof of ownership). Priority stays rule-based; an optional AI provider can add intake rationale but cannot make coverage decisions or change the priority.
- H2 and MySQL schemas are versioned with Flyway. The `cloud` profile uses MySQL, HikariCP, and Hibernate `validate` rather than production schema mutation.
- React calls the API through a typed fetch client. Nginx serves the SPA and proxies `/api`; Docker builds both images in stages and runs as non-root.

## Local startup

Requirements: Java 17 and Node.js 22.

Start the backend (H2, Flyway migrations, and demo accounts are configured by default):

```powershell
.\mvnw.cmd spring-boot:run
```

In another terminal:

```powershell
cd .\react-frontend
npm ci
npm run dev
```

Open `http://localhost:5173`. The login page has one-click demo access:

| Account | Username | Local demo password | Role |
|---|---|---|---|
| Policyholder | `policyholder1` | `ClaimFlowDemo!2026` | `POLICYHOLDER` |
| Adjuster | `adjuster1` | `ClaimFlowDemo!2026` | `ADJUSTER` |

These are local demonstration credentials only. Override `DEMO_ACCOUNT_PASSWORD` before starting the API if desired. Set a private `JWT_SECRET` of at least 32 characters outside local development. Do not reuse the development signing key in a deployment.

The API is at `http://localhost:8080`; Swagger UI is at `/swagger-ui/index.html` and health is at `/actuator/health`. Vite forwards `/api` requests to the local API.

## Docker deployment

Copy `.env.example` to `.env`. Set database credentials, a random `JWT_SECRET` of at least 32 characters, and a private `DEMO_ACCOUNT_PASSWORD` (at least 10 characters). Keep `.env` out of source control.

```powershell
Copy-Item .env.example .env
# Replace the placeholder values in .env before starting.
docker compose up --build
```

Open `http://localhost:8081`. Compose waits for MySQL and API health checks before starting dependent services. MySQL data is kept in the `claimflow_data` volume. Use `docker compose down -v` only when intentionally removing that data.

For a managed MySQL deployment, activate `cloud` and provide `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `JWT_SECRET`, and `DEMO_ACCOUNT_PASSWORD` through the platform's secret manager. HikariCP sizing can be tuned with `DB_POOL_MAX_SIZE`, `DB_POOL_MIN_IDLE`, and `DB_POOL_*_MS` settings. Never use the local signing key or demo password in production.

## API workflow

Routes are relative to `/api` through the frontend proxy; all require a bearer token except registration/login and health.

| Method | Route | Access | Use |
|---|---|---|---|
| `POST` | `/users/register` | Public | Register a policyholder |
| `POST` | `/users/login` | Public | Get a JWT and profile |
| `POST` | `/claims` | Policyholder | Submit a claim |
| `GET` | `/claims?status=UNDER_REVIEW` | Policyholder / adjuster | List own claims or review queue |
| `GET` | `/claims/{id}` | Owner / adjuster | Claim detail |
| `GET` | `/claims/{id}/history` | Owner / adjuster | Chronological audit timeline |
| `POST` | `/claims/{id}/review` | Adjuster / admin | Record a valid transition and payout |
| `POST` | `/claims/triage` | Authenticated | Check completeness and priority |
| `GET` | `/actuator/health` | Public | Service health |

## Verify

```powershell
.\mvnw.cmd -B test
cd .\react-frontend
npm ci
npm test
npm run build
```

End-to-end check: log in as `policyholder1`, submit an AUTO/HEALTH/PROPERTY claim, expand its detail to view the reference and audit timeline, then sign in as `adjuster1`. Start review, approve or partially approve (within the displayed policy cap), and mark an approved claim paid. Attempting an invalid transition or submitting the same policy/date/type twice should return a conflict response.
