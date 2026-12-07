# Recruitment Service

Part of **D-HRMS (Distributed HRMS)**. Owner: Person 2.

The Recruitment Service manages job offers, candidate profiles, applications, interviews, recruitment proposals and onboarding files. It owns its own database and communicates with the rest of the system through Keycloak (identity and authentication) and Apache Kafka (event messaging).

| Property | Technology / Value |
|---|---|
| Language / Framework | Java 21, Spring Boot 4.1.2 |
| Build Tool | Maven (wrapper included) |
| Database | MySQL 8.4 |
| Database Migrations | Flyway |
| ORM | Hibernate (`ddl-auto: validate`) |
| Security | Keycloak JWT / Spring Security Resource Server |
| Messaging | Apache Kafka (producer) |
| API Documentation | OpenAPI 3.1 / Springdoc 3.2.1 |
| Containerization | Docker / Docker Compose |
| Port | `8083` |

## Responsibilities

- **Job offers:** Create, publish, close and archive job offers. Public users can read published offers.
- **Candidates:** Manage candidate profiles, degrees, work experiences, skills, CVs and cover letters.
- **Applications:** Submit, follow and withdraw applications. Manage the application status workflow.
- **Interviews:** Schedule interviews, update them and record interview results.
- **Proposals:** HR sends a recruitment proposal; the candidate can accept or reject it.
- **Onboarding:** An onboarding file is automatically created when a candidate accepts a proposal. HR manages the onboarding process.

The service never accesses another service's database. Users from other services (creator, manager, interviewer and created employee) are represented by plain IDs.

## Architecture and Integration

The Recruitment Service is an independent Spring Boot microservice.

- **MySQL:** Stores recruitment data in its own database (`hrms_recruitment`).
- **Keycloak:** Provides identity management and JWT-based authentication.
- **Kafka:** Publishes recruitment events for other microservices.
- **Docker Compose:** Runs the service with the shared HRMS infrastructure.

The service does not directly access the databases of other microservices.

## Documentation

- **Swagger UI:** `http://localhost:8083/swagger-ui/index.html`
- **OpenAPI YAML:** [`docs/api/recruitment-service-openapi.yaml`](../../docs/api/recruitment-service-openapi.yaml)
- **OpenAPI endpoint:** `http://localhost:8083/recruitment-service-openapi.yaml`
- **Health endpoint:** `http://localhost:8083/actuator/health`

Swagger documentation routes are public.

## Run Locally

### Prerequisites

- Java 21
- Docker Desktop
- Maven wrapper (included in the project)
- Keycloak realm `hrms`
- Apache Kafka
- MySQL 8.4

### 1. Start MySQL

For standalone local development, MySQL can be started using:

```powershell
docker run -d --name recruitment-mysql --restart unless-stopped `
  -e MYSQL_ROOT_PASSWORD=root `
  -e MYSQL_DATABASE=recruitment_db `
  -p 3307:3306 mysql:8.4
```

This standalone configuration is intended only for local development.

### 2. Start Keycloak and Kafka

From the infrastructure directory:

```powershell
cd infrastructure
copy .env.example .env
```

Configure the required environment variables in `.env`, then start the infrastructure:

```powershell
docker compose up -d postgres keycloak kafka
```

Make sure the Keycloak realm `hrms` is configured.

### 3. Configure the Application

The default local configuration is defined in:

`src/main/resources/application.yml`

For local development, the default datasource URL is:

`jdbc:mysql://localhost:3307/recruitment_db`

The application can be configured through environment variables.

### 4. Start the Application

From the repository root:

```powershell
cd backend\recruitment-service
.\mvnw.cmd spring-boot:run
```

Flyway automatically applies database migrations during application startup.

### 5. Verify the Application

Health check:

`http://localhost:8083/actuator/health`

Swagger UI:

`http://localhost:8083/swagger-ui/index.html`

## Run with Docker Compose

The Recruitment Service is integrated into the team's Docker Compose infrastructure.

### Prerequisites

- Docker Desktop running.
- Java 21 and Maven wrapper to build the application JAR.
- Configured environment variables in `infrastructure/.env`.

### 1. Configure Environment Variables

From the infrastructure directory, configure the `.env` file.

Required MySQL variables include:

- `MYSQL_ROOT_PASSWORD`
- `RECRUITMENT_DB_USER`
- `RECRUITMENT_DB_PASSWORD`

Other services also require their corresponding database credentials.

**Important:** Never commit real credentials or share `.env` values publicly.

### 2. Build the Application

From the repository root:

```powershell
cd backend\recruitment-service
.\mvnw.cmd package -DskipTests
```

This generates:

`target/recruitment-service-0.0.1-SNAPSHOT.jar`

Note: `-DskipTests` skips automated tests. It does not validate them.

### 3. Build and Start the Infrastructure

From the repository root:

```powershell
cd infrastructure
```

Start MySQL and Kafka:

```powershell
docker compose up -d mysql kafka
```

Start the Recruitment Service:

```powershell
docker compose up -d recruitment-service
```

Docker Compose uses the existing team configuration and the Recruitment Service Dockerfile.

### 4. Check Container Status

```powershell
docker compose ps
```

Check the Recruitment Service logs:

```powershell
docker logs hrms-recruitment-service --tail 80
```

A successful startup should include a message similar to:

```text
Started RecruitmentServiceApplication
```

### 5. Verify the Service

Health endpoint:

`http://localhost:8083/actuator/health`

Swagger UI:

`http://localhost:8083/swagger-ui/index.html`

OpenAPI specification:

`http://localhost:8083/recruitment-service-openapi.yaml`

### Docker Configuration

The Recruitment Service uses:

| Component | Configuration |
|---|---|
| Docker Image | `infrastructure-recruitment-service` |
| Container | `hrms-recruitment-service` |
| Application Port | `8083` |
| MySQL Database | `hrms_recruitment` |
| MySQL Host | `mysql` |
| Kafka Host | `kafka:29092` |
| Upload Directory | `/app/uploads` |
| Upload Volume | `recruitment_uploads` |

The application runs as a non-root user inside the Docker container.

Uploaded documents are stored in a persistent Docker volume so that they are not lost when the container is recreated.

## Configuration

The main configuration is located in:

`src/main/resources/application.yml`

The following environment variables can override the default configuration:

| Variable | Default / Example | Purpose |
|---|---|---|
| `DB_USERNAME` | `root` | Local database username |
| `DB_PASSWORD` | `root` | Local database password |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3307/recruitment_db` | JDBC connection URL |
| `SPRING_DATASOURCE_USERNAME` | Configured in `.env` | Docker datasource username |
| `SPRING_DATASOURCE_PASSWORD` | Configured in `.env` | Docker datasource password |
| `RECRUITMENT_DB_USER` | Configured in `.env` | Recruitment MySQL user |
| `RECRUITMENT_DB_PASSWORD` | Configured in `.env` | Recruitment MySQL password |
| `MYSQL_ROOT_PASSWORD` | Configured in `.env` | MySQL root password |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8081/realms/hrms` | Expected JWT issuer |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka broker address |
| `UPLOAD_DIR` | `./uploads` | CV and cover letter storage directory |

For Docker Compose, the database URL points to the MySQL service:

`jdbc:mysql://mysql:3306/hrms_recruitment`

The Kafka broker address inside Docker is:

`kafka:29092`

Never commit real credentials. The following files and directories must remain excluded from Git:

- `.env`
- `uploads/`
- `*.pdf`
- `*.docx`
- `*.http`

## Security

The Recruitment Service uses Keycloak JWT authentication through Spring Security Resource Server.

Protected requests must include:

```http
Authorization: Bearer <access_token>
```

Realm roles are extracted from:

`realm_access.roles`

The candidate identity is obtained from the JWT `sub` claim.

The service does not trust candidate IDs supplied by the client when identifying the authenticated candidate.

### Public Routes

The following routes are publicly accessible:

- `GET /api/job-offers`
- `GET /api/job-offers/{id}` (published offers only)
- `/actuator/health`
- `/actuator/info`
- Swagger documentation routes
- OpenAPI specification endpoint

### Role-Based Access Control

| Area | Endpoints | Allowed Roles |
|---|---|---|
| Job Offers | `POST`, `PUT`, `PATCH .../status`, `DELETE` | `HR_ADMIN` |
| Candidates | `POST /api/candidates`, `POST .../documents` | `CANDIDATE` (owner) |
| Candidates | `GET /api/candidates` | `HR_ADMIN`, `MANAGER` |
| Candidates | `GET`, `PUT /api/candidates/{id}`, document download | Owner, `HR_ADMIN`, `MANAGER` (`PUT`: owner or `HR_ADMIN`) |
| Applications | `POST`, `GET /me`, `POST .../withdraw` | `CANDIDATE` (owner) |
| Applications | `GET` (list), `PATCH .../status` | `HR_ADMIN`, `MANAGER` |
| Applications | `POST .../accept` | `HR_ADMIN` |
| Interviews | Schedule, list, update and record result | `HR_ADMIN`, `MANAGER` |
| Interviews | Read one, list by application | Candidate concerned (internal notes hidden), `HR_ADMIN`, `MANAGER` |
| Proposals | `POST .../proposals` | `HR_ADMIN` |
| Proposals | Read | Candidate concerned, `HR_ADMIN` |
| Proposals | `PATCH .../respond` | `CANDIDATE` (owner) |
| Onboarding | All endpoints | `HR_ADMIN` |

## Application Workflow

The application status workflow is:

```text
SUBMITTED
    |
    v
UNDER_REVIEW
    |
    v
SHORTLISTED
    |
    v
INTERVIEW_SCHEDULED
    |
    v
INTERVIEW_COMPLETED
    |
    v
ACCEPTED
    |
    v
OFFER_SENT
    |
    v
OFFER_ACCEPTED
```

Additional transitions:

- `REJECTED` is reachable from every non-final status.
- `WITHDRAWN` is set by the candidate.

Final statuses:

- `REJECTED`
- `WITHDRAWN`
- `OFFER_ACCEPTED`

Every status change is handled by one method:

`ApplicationService.applyTransition`

Invalid transitions return HTTP `409 Conflict`.

### Workflow Operations

| Operation | Actor | Effect |
|---|---|---|
| `PATCH /applications/{id}/status` | HR or Manager | Only `UNDER_REVIEW`, `SHORTLISTED`, `REJECTED` |
| Schedule an interview | HR or Manager | `SHORTLISTED` → `INTERVIEW_SCHEDULED` |
| Record interview result | HR or Manager | `PASSED` / `FAILED` → `INTERVIEW_COMPLETED`; `ADDITIONAL_INTERVIEW` keeps `INTERVIEW_SCHEDULED` |
| `POST /applications/{id}/accept` | HR | `INTERVIEW_COMPLETED` → `ACCEPTED` |
| Send proposal | HR | `ACCEPTED` → `OFFER_SENT` |
| Candidate accepts | Candidate | `OFFER_ACCEPTED`; onboarding file created; `application.accepted` event published |
| Candidate rejects | Candidate | `REJECTED`; no onboarding file created |

### Additional Business Rules

- A candidate must have a profile and an uploaded CV before applying.
- Only `PUBLISHED` job offers before their deadline accept applications.
- Only one application is allowed per candidate and job offer.
- Only `DRAFT` job offers can be deleted.
- Job offer transitions are `DRAFT` → `PUBLISHED` → `CLOSED` → `ARCHIVED`.
- A proposal can be answered only once.
- Salaries use Java `BigDecimal` and MySQL `DECIMAL(12,2)`.

## Uploads and Document Storage

The service supports CV and cover letter uploads.

Supported formats:

- PDF
- DOCX

Maximum file size:

- 5 MB per file.

The application validates file signatures, not only file extensions.

Files are stored on disk using generated filenames rather than their original names.

Only the generated filename is stored in the database. The actual file path is never exposed through the API.

The upload directory is configurable through:

`UPLOAD_DIR`

In Docker, the directory is:

`/app/uploads`

The Docker Compose configuration uses a persistent volume named:

`recruitment_uploads`

## Kafka Events

The Recruitment Service publishes events to:

`hr.recruitment.events`

This topic is configured through:

`app.kafka.topic`

The Kafka message key is:

`applicationId`

Events are published after the database transaction commits.

If Kafka is unavailable, the failure is logged and does not make the business request fail.

### Published Events

| Event | When | Payload |
|---|---|---|
| `application.submitted` | Candidate submits an application | `applicationId`, `candidateKeycloakId`, `jobOfferId`, `jobOfferTitle`, `managerId` |
| `application.status.changed` | Every application status change | `applicationId`, `candidateKeycloakId`, `newStatus`, `jobOfferTitle` |
| `application.accepted` | Candidate accepts the proposal | `applicationId`, `candidateKeycloakId`, `jobOfferId`, `jobOfferTitle`, `plannedStartDate` |

### Standard Event Envelope

Events use the following envelope:

```json
{
  "eventId": "uuid",
  "eventType": "application.status.changed",
  "eventVersion": 1,
  "occurredAt": "2026-12-02T10:00:00Z",
  "producer": "recruitment-service",
  "correlationId": null,
  "payload": {}
}
```

Payloads contain IDs only. They do not contain CVs, salaries, email addresses or phone numbers.

## Error Handling

The service uses a standardized JSON error response.

Example:

```json
{
  "timestamp": "2026-12-02T10:00:00Z",
  "status": 409,
  "code": "BUSINESS_RULE_VIOLATION",
  "message": "Transition not allowed: SUBMITTED -> SHORTLISTED",
  "path": "/api/applications/1/status",
  "details": null
}
```

### Error Codes

| HTTP Status | Error Code | Description |
|---|---|---|
| 400 | `BAD_REQUEST` | Invalid request |
| 400 | `MALFORMED_REQUEST` | Malformed request body |
| 401 | `UNAUTHORIZED` | Missing or invalid authentication |
| 403 | `FORBIDDEN` | Insufficient permissions |
| 404 | `RESOURCE_NOT_FOUND` | Resource not found |
| 409 | `BUSINESS_RULE_VIOLATION` | Business rule or workflow violation |
| 409 | `DATA_CONFLICT` | Data conflict |
| 413 | `FILE_TOO_LARGE` | Uploaded file exceeds the allowed size |
| 422 | `VALIDATION_ERROR` | Request validation failed |
| 500 | `INTERNAL_ERROR` | Unexpected server error |

Validation errors include field-level details when available.

## Project Structure

```text
backend/recruitment-service/
├── Dockerfile
├── pom.xml
├── README.md
├── src/
│   ├── main/
│   │   ├── java/com/dhrms/recruitment_service/
│   │   │   ├── config/        Security and Kafka configuration
│   │   │   ├── controller/    REST controllers
│   │   │   ├── domain/        JPA entities and enums
│   │   │   ├── dto/           Request and response objects
│   │   │   ├── event/         Kafka event building and sending
│   │   │   ├── exception/     Error handling and global exception handler
│   │   │   ├── mapper/        Entity-to-DTO mapping
│   │   │   ├── repository/    Spring Data repositories
│   │   │   ├── security/      WebConfig and JWT current-user resolution
│   │   │   └── service/       Business logic and rules
│   │   └── resources/
│   │       ├── application.yml
│   │       └── db/migration/  Flyway migrations V1 to V5
│   └── test/
│       └── java/              Automated tests
└── target/                    Generated build artifacts (not committed)
```

The OpenAPI specification is located at:

`docs/api/recruitment-service-openapi.yaml`

## Validation Status

### Build and Deployment

The following steps have been successfully completed:

- Maven package build using `-DskipTests`.
- Docker image built successfully.
- MySQL container started and reached `healthy` status.
- Kafka container started.
- Recruitment Service container started successfully.
- Spring Boot startup confirmed in container logs.
- Actuator health endpoint returned `UP`.
- Swagger UI opened successfully.
- All documented endpoints were displayed without Swagger UI errors.
- OpenAPI YAML file was served by the application.

### Tests Still to Complete

The following validations should be completed before declaring the full service integration verified:

- Keycloak JWT authentication with valid and invalid tokens.
- Role-based access control and ownership checks.
- Candidate and job offer CRUD operations.
- Full application workflow.
- Document upload and download validation.
- Kafka event publication and payload verification.
- Behaviour when Kafka is unavailable.
- Automated unit and integration tests.

The Maven package command used `-DskipTests`, so the successful build does not mean automated tests passed.

## Known Limitations and Open Points

- **No transactional outbox:** An event can be lost if Kafka remains unavailable after the database transaction commits.
- **Default CANDIDATE role:** `CANDIDATE` is a default realm role, so any authenticated user with this role can create a candidate profile and apply.
- **Manager access scope:** Managers can currently see all applications. Restricting access to their own job offers requires a mapping between a Keycloak `sub` and an employee ID from Employee Service.
- **Employee references:** `createdById`, `managerId` and `interviewerId` are currently employee IDs supplied by the client.
- **Accepted application payload:** `application.accepted` contains IDs only. Employee Service may need the candidate's name and email to create the employee record. This needs to be agreed upon with the Employee Service owner.
- **Reapplication restriction:** A candidate who withdraws cannot apply again to the same offer because of the unique constraint on `candidate_id` and `job_offer_id`.
- **API contract additions:** Candidate document download, `GET /api/applications/{id}/interviews` and `GET /api/applications/{id}/proposal` were added to the team API contract.

## Security and Git Hygiene

Never commit:

- `.env` files containing credentials.
- Database passwords or access tokens.
- Uploaded CVs and cover letters.
- Personal candidate documents.
- Local build output such as `target/`.

The project uses Git ignore rules for sensitive and generated files.

Before committing, verify the staged files and ensure that no credentials or personal documents are included.

---

**D-HRMS – Recruitment Service**  
Java 21 | Spring Boot | MySQL | Keycloak | Apache Kafka | Docker