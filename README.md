# Activityual

Personal habit-tracking application built with five Spring Boot microservices, a SvelteKit frontend with custom web components, and Terraform configuration for AWS deployment.

Users can register accounts, create and manage habits, log daily completions (`DONE`, `COMPLETED`, or `MISSED`), and view streak analytics alongside timing and frequency suggestions.

---

## Project Layout

```text
activityual/
├── services/
│   ├── auth-service/             # Port 8081 - Sign-up, login, HS256 JWT issuance & validation
│   ├── activity-service/         # Port 8082 - Habit CRUD (title, frequency, category, notes)
│   ├── tracking-service/         # Port 8083 - Daily status logs + EventBridge event publisher
│   ├── analytics-service/        # Port 8084 - Event handler, streak/consistency math, DynamoDB store
│   ├── recommendation-service/   # Port 8085 - Peak-hour & frequency suggestions, DynamoDB store
│   └── analytics-lambda/         # Standalone AWS Lambda handler package
├── frontend/                     # SvelteKit UI (Svelte 5 runes + native custom elements)
├── components-stencil/           # Reusable Stencil web components (<streak-badge-stencil>)
└── infrastructure/terraform/     # VPC, ALB, ECS, ECR, RDS, DynamoDB, EventBridge, S3/CloudFront
```

---

## Services & Data Stores

| Component | Port | Responsibility | Persistence |
| :--- | :--- | :--- | :--- |
| `auth-service` | `8081` | User registration, salted SHA-256 password verification, JWT generation | Amazon RDS (MySQL) |
| `activity-service` | `8082` | Create, list, filter, update, and delete user habits | Amazon RDS (MySQL) |
| `tracking-service` | `8083` | Record `DONE`, `COMPLETED`, or `MISSED` entries and emit `ActivityCompleted` events | Amazon RDS (MySQL) |
| `analytics-service` | `8084` | Process activity events (`AnalyticsLambdaHandler`) and serve streak/consistency metrics | Amazon DynamoDB |
| `recommendation-service` | `8085` | Store and serve optimal habit time windows and frequency advice | Amazon DynamoDB |
| `frontend` | `5173` | SvelteKit routes (`/login`, `/dashboard`, `/activities`, `/tracking`, `/analytics`, `/recommendations`) | Browser `localStorage` |

---

## How the Request & Event Flow Works

1. **Authentication:** `/login` posts credentials to `auth-service` (`8081`). On success, the frontend stores the returned JWT and attaches `Authorization: Bearer <token>` to subsequent API calls.
2. **Habit Management:** `/activities` calls `activity-service` (`8082`), which validates the JWT signature via `JwtAuthInterceptor` and stores habit records in MySQL (`activityual_activity`).
3. **Activity Logging & Event Dispatch:** `/tracking` posts daily check-ins to `tracking-service` (`8083`). After persisting the row in MySQL (`activityual_tracking`), `EventBridgePublisher` emits an `ActivityCompleted` event envelope containing the user's log history.
4. **Analytics & Recommendations Calculation:** `AnalyticsLambdaHandler` processes the event payload to compute:
   - Current and longest consecutive day streaks
   - Overall consistency rate (`completed / total`)
   - Missed session count, percentage, and most-missed habit
   - Peak completion hour window and frequency adjustments
5. **Read Views:** `/analytics` and `/recommendations` fetch precomputed summaries from `8084` and `8085` and render them inside `<streak-badge>` and `<recommendation-banner>` custom elements.

---

## Running Locally

### Prerequisites
- Java 21 (or Java 17+) and Maven
- MySQL 8.0 running on `localhost:3306`
- Node.js 20+

### 1. Start the Backend Services
Each transactional service creates its MySQL schema automatically (`createDatabaseIfNotExist=true`) using the defaults below:

| Variable | Default | Used By |
| :--- | :--- | :--- |
| `RDS_ENDPOINT` | `localhost` | `auth`, `activity`, `tracking` |
| `RDS_USERNAME` | `root` | `auth`, `activity`, `tracking` |
| `RDS_PASSWORD` | `root` | `auth`, `activity`, `tracking` |
| `JWT_SECRET` | `ActivityualSuperSecretKeyForJwtSigning2026!` | All 5 services |

Run each service from its directory (or start all five together in Eclipse STS **Boot Dashboard**):

```bash
cd services/auth-service && mvn spring-boot:run
cd services/activity-service && mvn spring-boot:run
cd services/tracking-service && mvn spring-boot:run
cd services/analytics-service && mvn spring-boot:run
cd services/recommendation-service && mvn spring-boot:run
```

### 2. Start the Frontend
Vite proxies `/api/*` paths to ports `8081`–`8085` during local development (`frontend/vite.config.js`).

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

---

## AWS Infrastructure (`infrastructure/terraform`)

The Terraform configuration provisions the cloud environment across isolated network tiers:

- **Networking & Edge:** VPC split into public, private application, and private data subnets; Security Groups and Network ACLs; public Application Load Balancer routing `/api/*` paths to private ECS tasks; S3 + CloudFront for static frontend hosting.
- **Compute & Containers:** Private ECR repositories, ECS Fargate services with auto scaling, and AWS Lambda triggered by an EventBridge custom bus rule.
- **Data & Security:** RDS MySQL in private data subnets, DynamoDB tables for analytics/recommendation reads, Secrets Manager for database/JWT credentials, least-privilege IAM task roles, and CloudWatch log groups/alarms.

```bash
cd infrastructure/terraform
terraform init
terraform plan
terraform apply
```

---

## Architectural Notes & Trade-Offs

- **Polyglot Persistence (RDS + DynamoDB):** User accounts, habits, and raw tracking logs require relational integrity and ordered history queries, so they live in MySQL. Precomputed analytics and recommendations are keyed solely by `userId` and read frequently on dashboard loads, making DynamoDB key-value lookups a better fit.
- **Asynchronous Event Decoupling:** Computing streaks and hourly histograms inline during a check-in would slow down write latency and tightly couple `tracking-service` to analytics schemas. Emitting `ActivityCompleted` events decouples write paths from aggregation logic.
- **Stateless JWT Verification:** Each microservice verifies HS256 token signatures locally via a lightweight `HandlerInterceptor` rather than making a synchronous network hop to `auth-service` on every request.

## Running with Docker Compose

Start the three MySQL databases, DynamoDB Local, all five Spring Boot services, and the SvelteKit frontend together:

```bash
docker-compose up --build
```

- **Frontend UI:** `http://localhost:5173`
- **Microservices:** `8081` (Auth), `8082` (Activity), `8083` (Tracking), `8084` (Analytics), `8085` (Recommendation)
- **Databases:** MySQL instances on ports `3306`, `3307`, and `3308`; DynamoDB Local on port `8000`