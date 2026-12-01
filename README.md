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
├── frontend/                     # SvelteKit UI (Svelte 5 runes + native custom elements)
├── components-stencil/           # Reusable Stencil web components (<streak-badge-stencil>)
└── infrastructure/terraform/     # VPC, ALB, ECS, ECR, RDS, DynamoDB, EventBridge, S3/CloudFront
```

---

## Case Study Documentation

- [Postman Collection](docs/postman_collection.json) — importable API collection for all five services
- [User Walkthrough](docs/USER_WALKTHROUGH.md) — complete registration-to-recommendations scenario
- [Network Architecture](docs/NETWORK_ARCHITECTURE.md) — AWS VPC, security, event, and data flow diagrams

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

## AWS Deployment (CloudShell + AWS CodeBuild)

No local Docker Desktop or local AWS/Terraform CLI is required. Deploy from the AWS Console browser, using **AWS CloudShell** for source checkout and Terraform, and **AWS CodeBuild** for Maven builds and Docker image pushes.

The deployed topology contains:

- Five private ECS Fargate services: `auth-service`, `activity-service`, `tracking-service`, `analytics-service`, and `recommendation-service`.
- Three private RDS for MySQL 8.0 databases: `activityual_auth`, `activityual_activity`, and `activityual_tracking` on port `3306`.
- DynamoDB tables `ActivityAnalytics` and `ActivityRecommendations`, both partitioned by `userId` (`S`).
- A public ALB routing `/api/auth/*`, `/api/activities/*`, `/api/tracking/*`, `/api/analytics/*`, `/api/events/*`, and `/api/recommendations/*`.
- An `activityual-event-bus` EventBridge bus and Lambda processor for source `com.activityual.tracking` / detail type `ActivityCompleted`.
- S3 + CloudFront for the SvelteKit static build and Secrets Manager for RDS/JWT credentials.

### 1. Create backend state resources and clone in CloudShell

Open **AWS Console → CloudShell** (Linux). Create an S3 bucket for remote state and replace the region/bucket only if needed:

```bash
aws s3 mb s3://activityual-terraform-state --region us-east-1
git clone <YOUR_REPOSITORY_URL> activityual-java
cd activityual-java
```

If the repository is already cloned, use `cd activityual-java` and verify the root contains `services/`, `frontend/`, `infrastructure/terraform/`, and `buildspec.yml`.

### 2. Install Terraform and package the Lambda jar

In CloudShell, package the analytics service once; Terraform's `null_resource` also packages it when Maven inputs change:

```bash
cd services/analytics-service
chmod +x mvnw
./mvnw clean package -DskipTests
cd ../..
```

Install Terraform in CloudShell if it is not already available, for example with `sudo yum install -y terraform` or by downloading a pinned Terraform release.

### 3. Create ECR repositories

Terraform creates the exact repository names, but they can also be created explicitly before the first CodeBuild run:

```bash
AWS_REGION=$(aws configure get region)
for SERVICE in auth-service activity-service tracking-service analytics-service recommendation-service; do
  aws ecr describe-repositories --repository-names "$SERVICE" --region "$AWS_REGION" >/dev/null 2>&1 || \
  aws ecr create-repository --repository-name "$SERVICE" --region "$AWS_REGION"
done
```

### 4. Configure and run Terraform in CloudShell

Choose a strong database password and at least a 32-character JWT secret:

```bash
cd infrastructure/terraform
terraform init
terraform plan \
  -var="db_password=<YOUR_STRONG_RDS_PASSWORD>" \
  -var="jwt_secret=<YOUR_STRONG_32_PLUS_CHARACTER_JWT_SECRET>"
terraform apply \
  -var="db_password=<YOUR_STRONG_RDS_PASSWORD>" \
  -var="jwt_secret=<YOUR_STRONG_32_PLUS_CHARACTER_JWT_SECRET>"
terraform validate
terraform output
```

Keep secret values out of source control. Terraform stores database and JWT credentials in AWS Secrets Manager and passes them to ECS through task execution secrets.

### 5. Build and push images with AWS CodeBuild

In the AWS Console:

1. Open **CodeBuild → Build projects → Create build project**.
2. Connect the project to the source repository/branch containing this project.
3. Set **Operating system: Amazon Linux 2023**, **Runtime(s): Standard**, and enable **Docker-in-Docker** / privileged mode.
4. Use the repository root as the source directory and set **Buildspec** to `buildspec.yml`.
5. Select an IAM role with `AmazonEC2ContainerRegistryPowerUser` and source-repository read access.
6. Start the build. `buildspec.yml` runs `chmod +x mvnw && ./mvnw clean package -DskipTests` for all five services and pushes `:latest` images to ECR.

The build requires no local Docker installation. ECS uses the resulting ECR URLs; Terraform's `image_tag` defaults to `latest`.

If CodeBuild runs before the first `terraform apply`, ECR repositories are not yet present. Run Terraform once to create infrastructure/ECR, start CodeBuild, then run `terraform apply` again to create or update ECS task definitions.

### 6. Build and sync the SvelteKit frontend

Node builds can run in CloudShell:

```bash
cd "$HOME/activityual-java/frontend"
npm install
npm run build

cd ..
FRONTEND_BUCKET=$(terraform -chdir=infrastructure/terraform output -raw frontend_bucket_name)
aws s3 sync frontend/build/ "s3://$FRONTEND_BUCKET" --delete

CLOUDFRONT_DOMAIN=$(terraform -chdir=infrastructure/terraform output -raw cloudfront_domain_name)
printf 'https://%s\n' "$CLOUDFRONT_DOMAIN"
```

The frontend and `/api/*` traffic share the CloudFront distribution. API cache behavior forwards requests to the ALB.

### Terraform outputs

```bash
terraform -chdir=infrastructure/terraform output
terraform -chdir=infrastructure/terraform output -raw alb_dns_name
terraform -chdir=infrastructure/terraform output -raw cloudfront_domain_name
terraform -chdir=infrastructure/terraform output -raw frontend_bucket_name
terraform -chdir=infrastructure/terraform output -json ecr_repository_urls
terraform -chdir=infrastructure/terraform output -json rds_endpoints
```