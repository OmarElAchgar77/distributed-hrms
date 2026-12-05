# Employee Service — API Documentation (`employee-service`)

- **Base URL (Local):** `http://localhost:8080`
- **Actuator Health:** `http://localhost:8080/actuator/health`
- **Employee Health:** `http://localhost:8080/api/employees/health`
- **Authentication:** Bearer Token (Keycloak JWT) required for protected `/api/**` endpoints. The employee health endpoint is public.
- **Keycloak Realm:** `hrms`
- **JWT Issuer:** `http://localhost:8081/realms/hrms`
- **Database:** PostgreSQL (`hrms_employee`)
- **Kafka Topic:** `hrms.employee.events`

Employee Service is the source of truth for employee profiles, organizational structure, contracts, employee documents and bank account records. Other microservices must use this service's REST API or Kafka events rather than accessing its PostgreSQL database directly.

---

## 1. Employee Management (`employee-controller`)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/employees/health` | Public | Lightweight employee-service health endpoint. |
| `POST` | `/api/employees` | `HR_ADMIN` | Create an employee and perform the configured identity-provisioning workflow. |
| `GET` | `/api/employees/me` | `HR_ADMIN`, `MANAGER`, `EMPLOYEE` | Resolve the authenticated Keycloak user to their Employee Service profile. |
| `GET` | `/api/employees/{id}` | `HR_ADMIN`, `MANAGER`, `EMPLOYEE` | Get an employee profile. Service-level access rules still apply. |
| `GET` | `/api/employees` | `HR_ADMIN`, `MANAGER` | List employees with search, filtering and pagination. |
| `PUT` | `/api/employees/{id}` | `HR_ADMIN` | Update employee profile information. |
| `PATCH` | `/api/employees/{id}/status` | `HR_ADMIN` | Change the employee's active status. |
| `GET` | `/api/employees/{id}/manager` | `HR_ADMIN`, `MANAGER`, `EMPLOYEE` | Get the employee's manager information. |
| `GET` | `/api/employees/{id}/team` | `HR_ADMIN`, `MANAGER` | Get the employees in a manager's team; manager scope is checked by the service. |

### Employee list filters

`GET /api/employees` supports the implemented filters:

- `search` — search employee text fields.
- `departmentId` — filter by department.
- `positionId` — filter by position.
- `active` — filter by active/inactive status.
- `page`, `size`, and supported Spring Data sorting parameters for pagination.

Example:

```http
GET /api/employees?departmentId=1&active=true&page=0&size=10
Authorization: Bearer <KEYCLOAK_TOKEN>
```

### Employee self lookup

```http
GET /api/employees/me
Authorization: Bearer <KEYCLOAK_TOKEN>
```

The service uses the JWT subject (`sub`) to locate the linked user and employee record. Clients should use this endpoint instead of hardcoding the logged-in employee ID.

---

## 2. Departments (`department-controller`)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/departments` | `HR_ADMIN` | Create a department. |
| `GET` | `/api/departments` | Authenticated | List departments. The controller does not declare a narrower method-level role restriction for this route. |
| `GET` | `/api/departments/{id}` | `HR_ADMIN`, `MANAGER`, `EMPLOYEE` | Get department details. |
| `PUT` | `/api/departments/{id}` | `HR_ADMIN` | Update a department. |
| `DELETE` | `/api/departments/{id}` | `HR_ADMIN` | Delete a department, subject to domain constraints. |
| `PUT` | `/api/departments/{id}/manager` | `HR_ADMIN` | Assign or change the department manager. |
| `GET` | `/api/departments/{id}/employees` | `HR_ADMIN`, `MANAGER`, `EMPLOYEE` | List employees assigned to a department. |
| `POST` | `/api/departments/{id}/employees` | `HR_ADMIN` | Assign an employee to a department. |

---

## 3. Positions (`position-controller`)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/positions` | `HR_ADMIN` | Create a job position. |
| `GET` | `/api/positions` | `HR_ADMIN`, `MANAGER`, `EMPLOYEE` | List positions. |
| `GET` | `/api/positions/{id}` | `HR_ADMIN`, `MANAGER`, `EMPLOYEE` | Get position details. |
| `PUT` | `/api/positions/{id}` | `HR_ADMIN` | Update a position. |
| `DELETE` | `/api/positions/{id}` | `HR_ADMIN` | Delete a position, subject to domain constraints. |

---

## 4. Employment Contracts (`contract-controller` and employee routes)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/employees/{employeeId}/contracts` | `HR_ADMIN` | Create an employment contract for an employee. |
| `GET` | `/api/employees/{employeeId}/contracts` | `HR_ADMIN`, `EMPLOYEE` (own employee only) | List contracts for an employee. Employee ownership is enforced by the service. |
| `GET` | `/api/contracts/{id}` | `HR_ADMIN` | Get contract details. |
| `PUT` | `/api/contracts/{id}` | `HR_ADMIN` | Update contract details. |
| `PATCH` | `/api/contracts/{id}/status` | `HR_ADMIN` | Change contract status. |

Contract records include contract type, start/end dates and status. Contract creation and status changes are published to Kafka.

---

## 5. Employee Documents (`document-controller` and employee routes)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/employees/{employeeId}/documents` | `HR_ADMIN`, `EMPLOYEE` (own employee only) | Upload an employee document using multipart form data. |
| `GET` | `/api/employees/{employeeId}/documents` | `HR_ADMIN`, `EMPLOYEE` (own employee only) | List document metadata for an employee. |
| `GET` | `/api/documents/{id}` | `HR_ADMIN`, `EMPLOYEE` (ownership rules apply) | Download the stored document by its document ID. |
| `DELETE` | `/api/documents/{id}` | `HR_ADMIN` | Delete an employee document and its metadata. |

The default local storage directory is `./uploads/employee-documents`. The database stores document metadata; the file itself is stored on the configured filesystem path. Docker deployments must mount persistent storage for this directory.

---

## 6. Bank Accounts (`bank-account-controller`)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/employees/{employeeId}/bank-account` | `HR_ADMIN` | Create a bank account record for an employee. |
| `GET` | `/api/employees/{employeeId}/bank-account` | `HR_ADMIN` | Get the employee's bank account record. |
| `PUT` | `/api/employees/{employeeId}/bank-account` | `HR_ADMIN` | Update the employee's bank account record. |

Bank account information is restricted to HR administrators. It must not be included in Kafka event payloads or application logs.

---

## 7. Keycloak Roles and Authorization

Employee Service validates Keycloak JWTs as an OAuth2 Resource Server. `KeycloakRealmRoleConverter` maps realm roles to Spring Security authorities with the `ROLE_` prefix.

| Role | Access in Employee Service |
| :--- | :--- |
| `HR_ADMIN` | Employee and organization administration, contracts, documents and bank-account management. |
| `MANAGER` | Permitted employee/department/position read operations and team-related access. Manager team scope is enforced by service logic. |
| `EMPLOYEE` | Permitted self-service profile, contract and document operations. Ownership checks apply to employee-specific resources. |
| `CANDIDATE` | No employee-management permissions are declared for this role in the Employee Service controllers. |

A role annotation is not the only control: resource ownership and manager/team scope are also checked in the service layer where applicable. A user must not be able to access another employee's private documents, contracts or other restricted resources merely by changing an ID in the URL.

---

## 8. Kafka Events (`hrms.employee.events`)

Employee Service publishes employee lifecycle and organizational events to `hrms.employee.events` using `KafkaEventPublisher`.

### Common event envelope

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
| :--- | :--- |
| `eventId` | Unique event identifier (UUID). |
| `eventType` | Event name. |
| `eventVersion` | Event schema version. |
| `occurredAt` | Event timestamp (`Instant`). |
| `producer` | Producing service identifier. |
| `correlationId` | Correlation identifier (UUID). |
| `data` | Event-specific payload. |

### Published event catalogue

| Event | Data fields |
| :--- | :--- |
| `EmployeeCreated` | `employeeId`, `employeeNumber`, `firstName`, `lastName`, `email`, `departmentId`, `positionId`, `managerId`, `hireDate`, `active` |
| `EmployeeUpdated` | `employeeId`, `firstName`, `lastName`, `email`, `phoneNumber`, `address` |
| `EmployeeStatusChanged` | `employeeId`, `active`, `changeReason`, `effectiveDate` |
| `EmployeeDepartmentChanged` | `employeeId`, `previousDepartmentId`, `newDepartmentId`, `effectiveDate` |
| `EmployeePositionChanged` | `employeeId`, `previousPositionId`, `newPositionId`, `effectiveDate` |
| `EmployeeManagerChanged` | `employeeId`, `previousManagerId`, `newManagerId` |
| `EmployeeContractCreated` | `contractId`, `employeeId`, `contractType`, `startDate`, `endDate` |
| `EmployeeContractStatusChanged` | `contractId`, `employeeId`, `previousStatus`, `newStatus` |
| `EmployeeDocumentUploaded` | `documentId`, `employeeId`, `documentType`, `uploadedDate` |

Consumers should use `eventId` for duplicate detection and tolerate redelivery. Bank account data, credentials and other unnecessary sensitive fields must not be published.

---

## 9. Pagination and Standard HTTP Responses

Paginated list endpoints use Spring Data pagination parameters where supported:

```http
GET /api/employees?page=0&size=10&sort=id,asc
```

| HTTP Status | Meaning |
| :--- | :--- |
| `200 OK` | Request succeeded. |
| `201 Created` | Employee, department, position, contract or other resource created. |
| `400 Bad Request` | Invalid request or validation failure. |
| `401 Unauthorized` | Missing, invalid or expired Keycloak JWT. |
| `403 Forbidden` | Insufficient role or access outside the permitted ownership/team scope. |
| `404 Not Found` | Employee or requested resource does not exist. |
| `409 Conflict` | Duplicate resource or domain conflict. |

The global exception handler maps application errors into structured API error responses. The exact response body depends on the exception type.

---

## 10. Configuration

The current `application.yaml` uses these settings:

| Property / Environment Variable | Default or Description |
| :--- | :--- |
| `spring.application.name` | `employee-service` |
| Server port | Spring Boot default `8080` (not explicitly overridden in the current YAML). |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/hrms_employee` |
| `EMPLOYEE_DB_USER` | Required PostgreSQL username. |
| `EMPLOYEE_DB_PASSWORD` | Required PostgreSQL password. |
| `spring.kafka.bootstrap-servers` | `localhost:9092` in the current YAML. |
| `spring.security.oauth2.resourceserver.jwt.issuer-uri` | `http://localhost:8081/realms/hrms` in the current YAML. |
| `KEYCLOAK_ADMIN_BASE_URL` | `http://localhost:8081` |
| `KEYCLOAK_ADMIN_REALM` | `hrms` |
| `KEYCLOAK_SERVICE_CLIENT_ID` | Required Keycloak administrative service client ID. |
| `KEYCLOAK_SERVICE_CLIENT_SECRET` | Required Keycloak administrative service client secret. |
| `employee.documents.storage-dir` | `./uploads/employee-documents` |

Do not commit local credentials or `.env` files. Supply database and Keycloak client credentials through the runtime environment.

Hibernate uses `ddl-auto: validate`; the PostgreSQL schema must already exist and match the entity model. `open-in-view` is disabled. The current application configuration does not declare Flyway migrations for Employee Service.

---

## 11. Build and Run

Requirements:
- Java 21
- PostgreSQL database `hrms_employee` with the expected schema
- Kafka broker reachable at `localhost:9092` (or the configured bootstrap address)
- Keycloak realm `hrms` reachable at `localhost:8081`
- Required Employee database and Keycloak service-client environment variables

```bash
cd backend/employee-service

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"

./mvnw clean package
./mvnw spring-boot:run
```

If the credentials are defined in the project-level `infrastructure/.env`, load them from the Employee Service directory without printing their values:

```bash
set -a
source ../../infrastructure/.env
set +a
```

### Health checks

```bash
curl -i http://localhost:8080/api/employees/health
curl -i http://localhost:8080/actuator/health
```

---

## 12. Integration Rules

- Employee Service owns `hrms_employee`; other services must not query or update its tables directly.
- Use `GET /api/employees/{id}` or `GET /api/employees/me` for synchronous employee lookups.
- Use `hrms.employee.events` for asynchronous employee lifecycle updates.
- Forward the caller's bearer JWT when a downstream service calls an Employee endpoint that requires user authorization.
- Use employee IDs as references in other services; do not introduce cross-service database foreign keys.
- Persist uploaded documents outside ephemeral containers by mounting the storage directory.
- Do not publish bank-account information, credentials or password material in events.
