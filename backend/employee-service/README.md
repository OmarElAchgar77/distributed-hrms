# Employee Service

**Service:** `employee-service`
**Base package:** `com.hrms.employee`
**Runtime:** Java 21 / Spring Boot 4.1.3
**Database:** PostgreSQL (`hrms_employee`)
**Authentication:** Keycloak / OAuth2 Resource Server / JWT
**Kafka output topic:** `hrms.employee.events`
**Default port:** `8080`

Employee Service owns employee profiles, organizational structure, employment contracts, employee documents and bank account records. It also integrates with Keycloak to provision employee identities and publishes employee lifecycle events to Kafka.

It is the authoritative source for employee information consumed by other HRMS services. Other services use its REST API or Kafka events rather than accessing its PostgreSQL database directly.

## REST endpoint catalogue

### Employee management

| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/employees/health` | Public |
| POST | `/api/employees` | HR_ADMIN |
| GET | `/api/employees/me` | HR_ADMIN, MANAGER, EMPLOYEE |
| GET | `/api/employees/{id}` | HR_ADMIN, MANAGER, EMPLOYEE |
| GET | `/api/employees` | HR_ADMIN, MANAGER |
| PUT | `/api/employees/{id}` | HR_ADMIN |
| PATCH | `/api/employees/{id}/status` | HR_ADMIN |
| GET | `/api/employees/{id}/manager` | HR_ADMIN, MANAGER, EMPLOYEE |
| GET | `/api/employees/{id}/team` | HR_ADMIN, MANAGER |

Employee list filters include `search`, `departmentId`, `positionId` and `active`, together with pagination parameters such as `page` and `size`. The `/me` endpoint resolves the authenticated Keycloak identity to its Employee record. Manager and team endpoints expose the organizational hierarchy according to the caller's role and service-layer checks.

### Department management

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/departments` | HR_ADMIN |
| GET | `/api/departments` | Authenticated |
| GET | `/api/departments/{id}` | HR_ADMIN, MANAGER, EMPLOYEE |
| PUT | `/api/departments/{id}` | HR_ADMIN |
| DELETE | `/api/departments/{id}` | HR_ADMIN |
| PUT | `/api/departments/{id}/manager` | HR_ADMIN |
| GET | `/api/departments/{id}/employees` | HR_ADMIN, MANAGER, EMPLOYEE |
| POST | `/api/departments/{id}/employees` | HR_ADMIN |

Department management supports creation, updates, deletion, manager assignment and employee assignment.

### Position management

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/positions` | HR_ADMIN |
| GET | `/api/positions` | HR_ADMIN, MANAGER, EMPLOYEE |
| GET | `/api/positions/{id}` | HR_ADMIN, MANAGER, EMPLOYEE |
| PUT | `/api/positions/{id}` | HR_ADMIN |
| DELETE | `/api/positions/{id}` | HR_ADMIN |

### Contract management

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/employees/{employeeId}/contracts` | HR_ADMIN |
| GET | `/api/employees/{employeeId}/contracts` | HR_ADMIN, EMPLOYEE (ownership checked) |
| GET | `/api/contracts/{id}` | HR_ADMIN |
| PUT | `/api/contracts/{id}` | HR_ADMIN |
| PATCH | `/api/contracts/{id}/status` | HR_ADMIN |

Contracts contain employment type, effective dates and status. Contract creation and status changes are published as Kafka events.

### Employee document management

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/employees/{employeeId}/documents` | HR_ADMIN, EMPLOYEE (ownership checked) |
| GET | `/api/employees/{employeeId}/documents` | HR_ADMIN, EMPLOYEE (ownership checked) |
| GET | `/api/documents/{id}` | HR_ADMIN, EMPLOYEE |
| DELETE | `/api/documents/{id}` | HR_ADMIN |

Document upload uses multipart form data. Metadata is stored in PostgreSQL and the physical file is stored under the configured local storage directory. The document GET endpoint returns the stored document content.

### Bank account management

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/employees/{employeeId}/bank-account` | HR_ADMIN |
| GET | `/api/employees/{employeeId}/bank-account` | HR_ADMIN |
| PUT | `/api/employees/{employeeId}/bank-account` | HR_ADMIN |

Bank account information is restricted to HR administration endpoints. Bank account details and authentication credentials are not included in employee Kafka events.

Health endpoint: `/api/employees/health`
Actuator health: `/actuator/health`

## Authentication and authorization

Employee Service is an OAuth2 Resource Server. It validates bearer JWTs issued by Keycloak.

**Default Keycloak issuer:**

`http://localhost:8081/realms/hrms`

`KeycloakRealmRoleConverter` maps Keycloak realm roles into Spring Security authorities using the `ROLE_` prefix.

The HRMS role catalogue includes:

| Role | Main responsibilities in Employee Service |
|---|---|
| HR_ADMIN | Employee, department, position, contract, document and bank account administration |
| MANAGER | Access to permitted employee information and team/organizational hierarchy |
| EMPLOYEE | Access to permitted employee information and self-service resources |
| CANDIDATE | No employee-management permissions are granted by this service |

Controller-level role checks are supplemented by service-layer ownership and business-rule checks where implemented. Possession of the EMPLOYEE role alone does not grant access to another employee's private resources.

### Keycloak employee provisioning

The provisioning integration includes `EmployeeProvisioningService`, `KeycloakAdminClient` and `KeycloakAdminProperties`. Employee records are linked to their Keycloak identity through the stored Keycloak user identifier. Keycloak remains responsible for authentication; Employee Service does not store user passwords.

The administrative integration uses a Keycloak service client configured with client credentials. Keep its client secret outside source control.

## Domain model

- `User`: application user information and Keycloak identity mapping.
- `Employee`: employee profile, employee number, hire date, department, position and manager references.
- `Department`: organizational department and manager assignment.
- `Position`: job position and title.
- `Contract`: employment contract, contract type, effective dates and status.
- `EmployeeDocument`: document metadata and stored-file reference.
- `BankAccount`: employee banking information.
- `AuditLog`: audit information for relevant operations.

Employee Service owns these records. Other microservices must not create direct database relationships to Employee Service tables; they should use employee IDs, REST lookups and Kafka projections instead.

## Kafka event publication

**Topic:** `hrms.employee.events`

Employee Service publishes events using `KafkaEventPublisher`. Events use a common envelope:

```json
{
  "eventId": "uuid",
  "eventType": "EmployeeCreated",
  "eventVersion": 1,
  "occurredAt": "2026-12-05T12:00:00Z",
  "producer": "employee-service",
  "correlationId": "uuid",
  "data": {}
}
```

| Field | Description |
|---|---|
| `eventId` | Unique event identifier (UUID) |
| `eventType` | Event name |
| `eventVersion` | Event schema version |
| `occurredAt` | Event creation timestamp |
| `producer` | Producing service |
| `correlationId` | Request/event correlation identifier (UUID) |
| `data` | Event-specific payload |

### Published event catalogue

| Event | Main payload fields |
|---|---|
| `EmployeeCreated` | employeeId, employeeNumber, firstName, lastName, email, departmentId, positionId, managerId, hireDate, active |
| `EmployeeUpdated` | employeeId, firstName, lastName, email, phoneNumber, address |
| `EmployeeStatusChanged` | employeeId, active, changeReason, effectiveDate |
| `EmployeeDepartmentChanged` | employeeId, previousDepartmentId, newDepartmentId, effectiveDate |
| `EmployeePositionChanged` | employeeId, previousPositionId, newPositionId, effectiveDate |
| `EmployeeManagerChanged` | employeeId, previousManagerId, newManagerId |
| `EmployeeContractCreated` | contractId, employeeId, contractType, startDate, endDate |
| `EmployeeContractStatusChanged` | contractId, employeeId, previousStatus, newStatus |
| `EmployeeDocumentUploaded` | documentId, employeeId, documentType, uploadedDate |

Consumers should use `eventId` for duplicate-event detection and should not assume exactly-once delivery. Employee identifiers are used as Kafka message keys where applicable. Sensitive bank account information and authentication credentials must not be added to employee lifecycle event payloads.

### Integration with other services

Other HRMS services can consume `hrms.employee.events` to maintain their own local employee projections.

Examples:
- Payroll Service can react to employee creation and status changes.
- Leave Service can use employee identifiers and organizational information.
- Recruitment and Notification services can react to employee lifecycle events.

For synchronous lookups, services should use Employee Service REST endpoints instead of querying `hrms_employee` directly.

## Database

**Database:** `hrms_employee`
**Engine:** PostgreSQL
**Default connection:** `jdbc:postgresql://localhost:5432/hrms_employee`

Employee Service owns its database. No other service should read or write its tables directly.

Hibernate is configured with `ddl-auto: validate`, `show-sql: true` and `open-in-view: false`. The repository inspected for this README contains no Flyway migration files. The PostgreSQL database and required schema therefore need to be provisioned before application startup; Hibernate validates the mapped schema rather than generating it.

## File storage

Default document storage directory:

`./uploads/employee-documents`

Uploaded files are stored on the local filesystem, with metadata maintained by Employee Service. For Docker deployment, mount a persistent volume for this directory; otherwise replacing the container can result in loss of locally stored documents.

## Configuration

The following environment variables must be configured:

| Variable | Description |
|---|---|
| `EMPLOYEE_DB_USER` | PostgreSQL username |
| `EMPLOYEE_DB_PASSWORD` | PostgreSQL password |
| `KEYCLOAK_SERVICE_CLIENT_ID` | Keycloak administrative service client ID |
| `KEYCLOAK_SERVICE_CLIENT_SECRET` | Keycloak administrative service client secret |
| `KEYCLOAK_ADMIN_BASE_URL` | Keycloak base URL; default `http://localhost:8081` |
| `KEYCLOAK_ADMIN_REALM` | Keycloak realm; default `hrms` |

Current application configuration uses these defaults:

| Property | Default |
|---|---|
| Application name | `employee-service` |
| Server port | `8080` (Spring Boot default) |
| PostgreSQL URL | `jdbc:postgresql://localhost:5432/hrms_employee` |
| Kafka bootstrap server | `localhost:9092` |
| JWT issuer | `http://localhost:8081/realms/hrms` |
| Kafka topic | `hrms.employee.events` |
| Document storage | `./uploads/employee-documents` |

Database credentials and the Keycloak service-client secret must be supplied through the environment. Do not commit actual credentials or local `.env` files. When running in Docker, replace localhost addresses with the corresponding Compose service DNS names.

## Build and run

Requirements:
- Java 21
- PostgreSQL with the `hrms_employee` schema provisioned
- Kafka
- Keycloak realm `hrms` and a configured administrative service client

Run the service:

```bash
cd backend/employee-service

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"

./mvnw clean package
./mvnw spring-boot:run
```

Set the required environment variables before starting the application. If credentials are stored in the ignored local `infrastructure/.env`, load them without printing their values:

```bash
set -a
source ../../infrastructure/.env
set +a
```

Ensure `EMPLOYEE_DB_USER` and `EMPLOYEE_DB_PASSWORD` are also defined in the environment.

## Basic health checks

```bash
curl -i http://localhost:8080/api/employees/health
curl -i http://localhost:8080/actuator/health
```

## Important implementation notes

- Employee Service runs on Java 21 and Spring Boot 4.1.3.
- PostgreSQL is the authoritative database for employee records.
- Keycloak is responsible for authentication and identity management.
- Realm roles are mapped into Spring Security authorities by the role converter.
- Employee and contract lifecycle changes are published to Kafka using a versioned event envelope.
- Employee documents are stored on local disk; persistent storage is required in container deployments.
- Hibernate validates the existing schema at startup; it does not create or update the schema.
- Other microservices must integrate through REST and Kafka, not direct SQL access.
- Bank account data and credentials must never be exposed in Kafka event payloads.
