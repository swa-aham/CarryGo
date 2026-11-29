# CarryGo

CarryGo is a peer-to-peer package delivery marketplace API built with Java 17 and Spring Boot 3.5.7. Travelers publish trips and send offers on package requests; senders accept offers and track delivery progress.

## Backend capabilities

- JWT registration and login, user profiles, roles, and public ratings
- Trip and package listings, ownership-protected edits, and route/capacity matching
- Package image URLs and optional Cloudinary uploads
- Trip offers, sender acceptance/rejection, delivery status history, and participant reviews
- Stateless Spring Security, configurable CORS, and OpenAPI/Swagger documentation
- Java 17 / Spring Boot 3.5.7
- PostgreSQL / Neon-ready configuration
- Existing Flyway migration `V1__create_initial_schema.sql` retained for Neon compatibility
- H2 test profile

## Technology stack

- Spring Web, Validation, Data JPA, Security
- PostgreSQL and Flyway
- JWT and BCrypt
- Cloudinary Java SDK
- springdoc OpenAPI
- JUnit 5 and Mockito
- Maven and Docker

## Architecture

The application uses a modular-monolith layered structure:

```text
com.carrygo
├── config
├── security
├── controller
├── service
├── repository
├── entity
├── dto/request
├── dto/response
├── enums
├── exception
├── mapper
└── util
```

## Neon PostgreSQL setup

1. Sign in to Neon and create a project.
2. Create or select a PostgreSQL database (the default is commonly `neondb`).
3. Open the project dashboard and copy the connection string for your branch.
4. Neon provides pooled and direct connection strings. Use the pooled JDBC-style URL for application runtime.
5. Convert the JDBC URL to the Spring format:

   ```text
   jdbc:postgresql://<host>/<database>?sslmode=require&channelBinding=require
   ```

6. Copy `.env.example` to `.env` and replace its placeholders. Spring loads this optional properties file locally; deployment platforms should use their environment-variable settings instead.
7. Set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` without quotes.
8. Set a 32-byte-or-longer random `JWT_SECRET`.
9. Run Flyway by starting the application: `./mvnw spring-boot:run`.
10. Never commit `.env` or database credentials.

PowerShell example:

```powershell
$env:DB_URL='jdbc:postgresql://ep-example-pooler.region.aws.neon.tech/neondb?sslmode=require&channelBinding=require'
$env:DB_USERNAME='neondb_owner'
$env:DB_PASSWORD='<database-password>'
$env:JWT_SECRET='<long-random-secret>'
.\mvnw.cmd spring-boot:run
```

For a deployed service, configure the same variables as platform secrets.

## Database model

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigns
    USERS ||--o{ TRIPS : publishes
    USERS ||--o{ PACKAGE_REQUESTS : creates
    PACKAGE_REQUESTS ||--o{ PACKAGE_IMAGES : contains
    TRIPS ||--o{ OFFERS : produces
    PACKAGE_REQUESTS ||--o{ OFFERS : receives
    OFFERS ||--|| DELIVERIES : creates
    PACKAGE_REQUESTS ||--|| DELIVERIES : tracks
    DELIVERIES ||--o{ DELIVERY_STATUS_HISTORY : has
    USERS ||--o{ DELIVERY_STATUS_HISTORY : updates
    DELIVERIES ||--o{ REVIEWS : receives
    USERS ||--o{ REVIEWS : writes
```

The initial migration creates foreign keys, identity primary keys, status/value constraints, unique offer, delivery, and review protections, and indexes for route/listing queries.

## Cloudinary setup

Cloudinary credentials are optional for application startup. Set:

```text
CLOUDINARY_CLOUD_NAME
CLOUDINARY_API_KEY
CLOUDINARY_API_SECRET
```

When omitted, the image-storage implementation can remain disabled until credentials are supplied. Never expose API secrets in API responses or logs.

## Environment variables

| Variable | Required | Purpose |
|---|---:|---|
| `DB_URL` | Yes for PostgreSQL runtime | Neon JDBC URL |
| `DB_USERNAME` | Yes | Database user |
| `DB_PASSWORD` | Yes | Database password |
| `PORT` | No | HTTP listen port; defaults to `8080`, supplied by Render |
| `JWT_SECRET` | Yes | JWT signing secret |
| `JWT_EXPIRATION_MS` | No | Access-token lifetime; default 86400000 ms |
| `JWT_EXPIRATION` | No | Alias for `JWT_EXPIRATION_MS`; takes precedence when set |
| `CLOUDINARY_CLOUD_NAME` | No | Cloudinary cloud name |
| `CLOUDINARY_API_KEY` | No | Cloudinary API key |
| `CLOUDINARY_API_SECRET` | No | Cloudinary API secret |
| `CORS_ALLOWED_ORIGINS` | Required for cross-origin production frontend | Comma-separated exact frontend origins; no wildcard |

## Run locally

```powershell
Copy-Item .env.example .env
# Fill DB_URL, DB_USERNAME, DB_PASSWORD, and JWT_SECRET in .env first.
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Tests use H2 and do not require Neon credentials. The test profile also disables Flyway. The local server uses `PORT` when set and otherwise listens on port 8080.

## API documentation

After startup:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

### API routes

| Method | Route | Access |
|---|---|---|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |
| GET | `/api/auth/me` | Authenticated |
| GET, PUT | `/api/profiles/me` | Authenticated |
| GET | `/api/profiles/{id}` | Public |
| GET | `/api/profiles/{id}/reviews` | Public |
| GET, POST | `/api/trips` | Public read; traveler create |
| GET, PUT, DELETE | `/api/trips/{id}` | Public read; owner update/cancel |
| GET | `/api/trips/mine` | Authenticated |
| GET | `/api/trips/{id}/matches` | Authenticated |
| GET, POST | `/api/packages` | Public read; sender create |
| GET, PUT, DELETE | `/api/packages/{id}` | Public read; owner update/cancel |
| GET | `/api/packages/mine` | Authenticated |
| GET | `/api/packages/{id}/matches` | Authenticated |
| POST, DELETE | `/api/packages/{id}/images[/{imageId}]` | Package owner |
| POST | `/api/packages/{id}/offers` | Trip owner |
| GET | `/api/packages/{id}/offers` | Package owner |
| GET | `/api/offers/sent`, `/api/offers/received`, `/api/offers/{id}` | Participant |
| PATCH | `/api/offers/{id}/accept`, `/reject`, `/withdraw` | Package owner or offer owner as applicable |
| GET | `/api/deliveries/mine`, `/api/deliveries/{id}`, `/api/deliveries/{id}/history` | Delivery participant |
| PATCH | `/api/deliveries/{id}/status` | Delivery participant with stage-specific permissions |
| POST | `/api/deliveries/{id}/reviews` | Participant after completion |

Listing endpoints accept Spring pagination parameters such as `page=0&size=20&sort=departureDate,asc`.

### Sender-to-traveler workflow

1. Register a traveler and sender with `POST /api/auth/register`, passing `role` as `TRAVELER` or `SENDER`; `roles` can contain both.
2. Use the returned `token` as `Authorization: Bearer <token>`.
3. Traveler publishes a trip with `POST /api/trips`.
4. Sender creates a package request with `POST /api/packages`.
5. View eligible routes at `GET /api/packages/{packageId}/matches`.
6. Traveler submits an offer at `POST /api/packages/{packageId}/offers`.
7. Sender accepts it with `PATCH /api/offers/{offerId}/accept`; acceptance creates a delivery transactionally.
8. Traveler updates `PICKED_UP`, then `IN_TRANSIT` via `PATCH /api/deliveries/{deliveryId}/status`.
9. Sender confirms `DELIVERED`.
10. Either participant creates a review with `POST /api/deliveries/{deliveryId}/reviews`.

Image upload uses multipart form data with a `file` field. Only JPEG, PNG, and WebP content up to 5 MB are accepted; packages allow at most five images. Image upload returns `503 Service Unavailable` until all Cloudinary settings are provided.

## Production deployment: Render + Neon + Vercel

The backend and standalone frontend are separate projects. Deploy the backend to Render and the frontend to Vercel; keep PostgreSQL on Neon. Do not put database credentials, JWT secrets, or Cloudinary secrets in the frontend.

### 1. Prepare PostgreSQL on Neon

1. Create a Neon project and an **empty database** for CarryGo. To check a first migration safely, use a disposable Neon project/database rather than a database containing production data.
2. Copy the database host, database name, user and password from Neon. Use the pooled host for a long-running web service if desired.
3. Configure `DB_URL` in JDBC form, for example `jdbc:postgresql://<neon-host>/<database>?sslmode=require`. Supply username/password separately as `DB_USERNAME` and `DB_PASSWORD`.
4. On first startup against the empty database, Flyway applies `V1__create_initial_schema.sql`; Hibernate then validates the resulting tables (`ddl-auto=validate`). Existing schemas with a recorded Flyway V1 are left in place and the applied migration is skipped. The migration contains `CREATE`/`INSERT` statements only—no `DROP`, `TRUNCATE`, or database recreation.
5. Never test migrations against a database with valuable data. Back up existing data before any schema change. If an existing database has the tables but no Flyway history, stop and assess/baseline it explicitly rather than deleting or recreating objects.

### 2. Deploy the backend on Render

1. In Render, create a **Web Service** from the backend Git repository and select **Docker** as the runtime. The Dockerfile is at the repository root; the Docker build compiles the Java 17 application itself.
2. Set these environment variables in Render (do not commit them):

   | Key | Value |
   |---|---|
   | `DB_URL` | Neon JDBC URL, including `sslmode=require` |
   | `DB_USERNAME` | Neon database user |
   | `DB_PASSWORD` | Neon database password |
   | `JWT_SECRET` | New cryptographically random value, at least 32 bytes |
   | `CORS_ALLOWED_ORIGINS` | Exact Vercel production origin, e.g. `https://carrygo.vercel.app`; comma-separate explicitly approved preview origins |
   | `CLOUDINARY_CLOUD_NAME` | Optional Cloudinary cloud name |
   | `CLOUDINARY_API_KEY` | Optional Cloudinary API key |
   | `CLOUDINARY_API_SECRET` | Optional Cloudinary API secret |

   Render supplies `PORT`; Spring binds to it. Do not add a trailing slash to CORS origins. Do not use `*` with credentials.
3. Deploy manually when ready. Render applies pending Flyway migrations at startup. The platform's `/v3/api-docs` endpoint can be used as a basic HTTP health check.
4. Swagger is available at `https://<render-service>.onrender.com/swagger-ui.html`; OpenAPI JSON is at `/v3/api-docs`.

### 3. Deploy the frontend on Vercel

1. Import the standalone `carrygo-frontend` project into Vercel. Set its project root to the frontend directory, build command to `npm run build`, and output directory to `dist`.
2. Add the Vercel environment variable `VITE_API_BASE_URL=https://<render-service>.onrender.com` for **Production** (and Preview if previews should call the backend). Use the backend origin only, without `/api` or a trailing slash. Production builds intentionally fail if this variable is empty, avoiding an accidental localhost or same-origin API target.
3. Set the exact deployed Vercel URL in the Render `CORS_ALLOWED_ORIGINS` value. Add a separate, explicitly approved preview origin if needed. Redeploy the frontend after changing build-time environment variables.
4. `vercel.json` rewrites client-side routes to `index.html`; API requests go directly to the Render API.

### 4. Configure optional Cloudinary uploads

Create a Cloudinary account and set all three Cloudinary variables on Render. The backend starts without them, but uploads return HTTP 503 until all three are present. Uploads accept valid JPEG, PNG or WebP images, up to 5 MB each and five images per package. After configuring the credentials, verify an upload using a non-sensitive test image, then confirm the returned secure URL and image deletion workflow in the app. Never add Cloudinary secrets to Vercel.

### Migration verification limitation

The migration has been reviewed for PostgreSQL syntax and non-destructive operations, and Hibernate/Flyway behavior is configured with `ddl-auto=validate`. A fresh PostgreSQL execution was not run as part of this workspace check: Docker Desktop's Linux engine and local PostgreSQL/`psql` are unavailable. Validate it on a disposable empty Neon database before production rollout; do not infer fresh-PostgreSQL compatibility solely from the H2 test profile.

## Docker

```powershell
.\mvnw.cmd clean package
docker build -t carrygo-backend .
docker run --env-file .env -e PORT=8080 -p 8080:8080 carrygo-backend
```

The multi-stage Dockerfile builds on Java 17 and runs the JAR as a non-root user. `--env-file` should point to a local, ignored `.env` containing real local credentials; never commit it. The container needs the same database, JWT and CORS variables as Render. Cloudinary values remain optional.

## Main endpoints

- `POST /api/auth/register`, `POST /api/auth/login`
- `GET/PUT /api/profiles/me`, `GET /api/profiles/{id}`
- `GET/POST /api/trips`, `GET/PUT/DELETE /api/trips/{id}`, `GET /api/trips/{id}/matches`
- `GET/POST /api/packages`, `GET/PUT/DELETE /api/packages/{id}`, `GET /api/packages/{id}/matches`
- `POST /api/packages/{id}/offers`, `GET /api/packages/{id}/offers`, `POST /api/offers/{id}/accept|reject`
- `GET /api/deliveries/mine`, `PATCH /api/deliveries/{id}/status`, `POST /api/deliveries/{id}/reviews`

Protected endpoints require `Authorization: Bearer <JWT>`. Offer, delivery, and review operations enforce ownership and participant rules.
