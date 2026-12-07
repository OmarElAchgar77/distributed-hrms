# Payroll Service — API Documentation (`payroll-service`)

- **Base URL (Local):** `http://localhost:8084`
- **Swagger UI:** `http://localhost:8084/swagger-ui.html`
- **OpenAPI Spec:** `http://localhost:8084/v3/api-docs`
- **Actuator Health:** `http://localhost:8084/actuator/health`
- **Authentication:** Bearer Token (Keycloak JWT) required on protected `/api/**` endpoints.
- **Database:** PostgreSQL (`hrms_payroll`)
- **Kafka output topic:** `hrms.payroll.events`
- **Kafka input topics:** `hrms.leave.events`, `hrms.attendance.events`

Payroll Service owns salary records, payroll processing, local leave/absence projections, payroll events and immutable payslip snapshots. It does not read or write the Employee Service or Leave Service databases. Employee and leave references are external IDs and local projections rather than cross-service JPA relationships.

---

## 1. Salary Management (`salary-controller`)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/salaries` | `HR_ADMIN` | Create an effective-dated salary record for an employee. |
| `GET` | `/api/salaries` | `HR_ADMIN` | List salary records. |
| `GET` | `/api/salaries/{id}` | `HR_ADMIN` | Get a salary record by its ID. |
| `GET` | `/api/salaries/employee/{employeeId}` | `HR_ADMIN`, owning `EMPLOYEE` | Get salary records for an employee; employees may request only their own employee ID. |
| `PUT` | `/api/salaries/{id}` | `HR_ADMIN` | Create a new effective-dated salary slice/update salary terms while retaining history. |
| `PATCH` | `/api/salaries/{id}/status` | `HR_ADMIN` | Change salary record status. |

Salary records contain an employee ID, base salary, currency, effective start/end dates and status. Salary history is retained using effective-dated records; overlapping active salary periods are rejected.

---

## 2. Payroll Runs (`payroll-controller`)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/payrolls` | `HR_ADMIN` | Create a payroll run for a `YearMonth` period in `DRAFT` status. |
| `GET` | `/api/payrolls` | `HR_ADMIN` | List payroll runs. |
| `GET` | `/api/payrolls/{id}` | `HR_ADMIN` | Get payroll run details and totals. |
| `POST` | `/api/payrolls/{id}/calculate` | `HR_ADMIN` | Calculate payroll and generate payslips for eligible employees. |
| `POST` | `/api/payrolls/{id}/validate` | `HR_ADMIN` | Validate a calculated payroll run and its totals. |
| `POST` | `/api/payrolls/{id}/publish` | `HR_ADMIN` | Publish a validated payroll run and mark its payslips as sent. |
| `GET` | `/api/payrolls/{id}/employees` | `HR_ADMIN` | List employee-level results and generated payslip references for a payroll run. |

### Create payroll request

`POST /api/payrolls`

```json
{
  "period": "2026-12"
}
```

`period` uses the `YYYY-MM` representation of Java `YearMonth`. A payroll run is unique per period.

### Calculate payroll request

`POST /api/payrolls/{id}/calculate`

The request body is optional. When adjustments are needed, the implemented request shape is:

```json
{
  "adjustments": [
    {
      "employeeId": 15,
      "bonus": 500.00,
      "deductions": 100.00
    }
  ]
}
```

Adjustment amounts must be non-negative. An adjustment must refer to an employee included in the payroll run, and duplicate adjustments for the same employee are rejected.

### Payroll lifecycle

```text
DRAFT -> CALCULATED -> VALIDATED -> PUBLISHED
```

- `DRAFT`: payroll run created; calculation has not completed.
- `CALCULATED`: eligible employees have been processed and payslips generated.
- `VALIDATED`: payroll totals and employee/payslip results passed validation.
- `PUBLISHED`: payroll has been published and payslips are marked `SENT`.

The lifecycle endpoints enforce the allowed transition order. A run cannot be calculated again after leaving `DRAFT`, validated before calculation or published before validation.

---

## 3. Payslips (`payslip-controller` and employee payslip controller)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/payslips/me` | `EMPLOYEE` | List the authenticated employee's payslips. Only published/sent payslips are visible to employees. |
| `GET` | `/api/payslips/{id}` | `HR_ADMIN`, owning `EMPLOYEE` | Get a payslip by ID; employee ownership is checked. |
| `GET` | `/api/payslips/{id}/download` | `HR_ADMIN`, owning `EMPLOYEE` | Download the payslip PDF. |
| `GET` | `/api/employees/{employeeId}/payslips` | `HR_ADMIN` | List payslips for a specified employee. |

A payslip contains the payroll run ID, employee ID, period, currency, base/gross salary, bonuses, deductions, absence deductions, net salary, status, generation timestamp and a frozen employee snapshot.

Reading or downloading a payslip returns the stored snapshot; it does not recalculate historical salary or employee data from the current Employee Service record.

### Payslip statuses

| Status | Meaning |
| :--- | :--- |
| `DRAFT` | Initial state, if used by the payslip workflow. |
| `GENERATED` | Payslip generated during payroll calculation. |
| `VALIDATED` | Payslip validated with its payroll run. |
| `SENT` | Payslip made available as part of payroll publication. |

`SENT` represents the service's published payslip state; it does not independently prove that an external email or notification was delivered.

---

## 4. Authentication and Authorization

Payroll Service validates Keycloak JWTs as an OAuth2 Resource Server. The default issuer is:

`http://localhost:8081/realms/hrms`

| Role | Access in Payroll Service |
| :--- | :--- |
| `HR_ADMIN` | Salary administration, payroll-run management, validation/publication and administrative payslip access. |
| `EMPLOYEE` | Read own salary through the employee salary route; list/read/download own published payslips. |
| `MANAGER` | No salary or payroll-run administration permissions are granted by this service. |
| `CANDIDATE` | No Payroll Service permissions are granted. |

The service does not define a separate `PAYROLL_ADMIN` role. HR payroll administration is assigned to `HR_ADMIN`. Employee ownership is resolved through Employee Service, not by trusting the employee ID supplied in the URL.

---

## 5. Employee Service Integration (REST)

**Default Employee Service URL:** `http://localhost:8080`

Payroll uses Employee Service for synchronous employee lookups:

- `GET /api/employees/{employeeId}` — validate an employee and obtain the employee profile/snapshot used during salary creation and payroll calculation.
- `GET /api/employees/me` — resolve the authenticated employee for self-service payslip access and ownership checks.

The caller's Keycloak bearer JWT is forwarded to Employee Service for user-scoped calls. Payroll never connects to the `hrms_employee` database.

Configure `EMPLOYEE_SERVICE_BASE_URL` when the Employee Service is not reachable at the default local URL. In Docker Compose, use the Employee Service container DNS name rather than `localhost`.

---

## 6. Leave and Attendance Integration (Kafka consumers)

Payroll consumes two raw event topics published by the current Leave & Attendance implementation:

- `hrms.leave.events`
- `hrms.attendance.events`

These input records are currently raw event DTO JSON, not the versioned common envelope used by Employee Service and Payroll's own output events.

### Leave approval event

Topic: `hrms.leave.events`

```json
{
  "leaveId": 41,
  "employeeId": 15,
  "validatorId": 2,
  "startDate": "2026-12-10",
  "endDate": "2026-12-12"
}
```

Payroll stores the complete approved date range as a `LEAVE` projection. With the current source DTO, Payroll conservatively treats this event as paid and non-deductible.

### Leave cancellation event

Topic: `hrms.leave.events`

```json
{
  "leaveId": 41,
  "employeeId": 15,
  "reason": "Cancelled by employee"
}
```

Payroll deactivates the corresponding `LEAVE` projection. A cancellation received before its approval creates an inactive tombstone so an older approval cannot reactivate it.

### Absence recorded event

Topic: `hrms.attendance.events`

```json
{
  "absenceId": 88,
  "employeeId": 15,
  "absenceDate": "2026-12-14",
  "absenceType": "UNJUSTIFIED"
}
```

Current mapping in Payroll:

| `absenceType` | Stored `paid` | `deductionEligible` | Payroll effect |
| :--- | :---: | :---: | :--- |
| `UNJUSTIFIED` | `false` | `true` | Eligible for absence deduction. |
| `JUSTIFIED` | `true` | `false` | No absence deduction. |
| `ANNUAL_LEAVE` | `true` | `false` | No absence deduction. |

The current `AbsenceRecordedEvent` provides a single `absenceDate`, so Payroll stores it as a one-day range. It does not receive a start/end range from this event.

### Event ordering and idempotency note

The source Leave/Attendance DTOs do not carry the common envelope's `eventId` and `occurredAt`. Payroll currently derives a deterministic event UUID from the Kafka topic, record timestamp and payload and uses the Kafka record timestamp for ordering/replay checks. This is an adapter for the current raw-event contract, not a substitute for a shared versioned event contract.

**Known contract limitation:** `LeaveApprovedEvent` does not contain `leaveType` or a `paid` flag. Therefore Payroll cannot distinguish an approved `UNPAID` leave from other approved leave types and currently treats all approved leave events as paid/non-deductible. This must be resolved before relying on unpaid-leave deductions in production.

---

## 7. Payroll Calculation Rules (Academic Implementation)

The implemented calculation is a simplified academic payroll model, not a statutory payroll/tax engine.

- Base salary is a monthly amount and is prorated by eligible calendar days when a salary starts or ends during the month.
- Multiple non-overlapping effective-dated salary slices can contribute to one employee's monthly calculation.
- Gross salary = prorated base salary + bonuses.
- Unpaid absence deduction = monthly base salary divided by the number of calendar days in the month, multiplied by distinct unpaid, deduction-eligible calendar days overlapping the period.
- Net salary = gross salary − other deductions − unpaid absence deductions.
- Paid leave and non-deductible absences remain in the local projection but do not reduce salary.
- Overlapping leave/absence dates are counted once per employee and period.
- The service rejects overlapping active salary slices, inconsistent currencies and invalid/duplicate adjustments.

Taxes, statutory contributions, working-day/holiday calendars and jurisdiction-specific labor rules are outside this simplified implementation and must be added from agreed business requirements before production payroll use.

---

## 8. Payroll Event Publication (`hrms.payroll.events`)

Payroll publishes its own events to `hrms.payroll.events` using a common envelope:

```json
{
  "eventId": "uuid",
  "eventType": "PayrollCalculated",
  "eventVersion": 1,
  "occurredAt": "2026-12-05T12:00:00Z",
  "producer": "payroll-service",
  "correlationId": "uuid",
  "data": {}
}
```

Published event types include:

- `SalaryCreated`
- `SalaryUpdated`
- `SalaryStatusChanged`
- `PayrollRunStarted`
- `PayrollCalculated`
- `PayslipGenerated`
- `PayrollValidated`
- `PayrollPublished`
- `PayslipPublished`

Payroll domain events are written to the `outbox_events` table in the same transaction as their business change. A scheduled dispatcher publishes pending events with retry/backoff. Delivery is at-least-once; downstream consumers must deduplicate using `eventId`.

---

## 9. Pagination and Standard HTTP Responses

Collection endpoints return paginated results where their controller/service uses Spring Data pagination. The response includes fields such as `content`, `pageable`, `number`, `size`, `totalElements` and `totalPages`.

| HTTP Status | Meaning |
| :--- | :--- |
| `200 OK` | Request succeeded. |
| `201 Created` | Salary or payroll resource created. |
| `400 Bad Request` | Invalid request, validation error or invalid payroll state transition. |
| `401 Unauthorized` | Missing, invalid or expired Keycloak JWT. |
| `403 Forbidden` | Insufficient role or attempt to access another employee's protected data. |
| `404 Not Found` | Salary, payroll run, payslip or employee resource not found. |
| `409 Conflict` | Duplicate payroll period, overlapping salary periods or domain conflict. |
| `502 Bad Gateway` / `503 Service Unavailable` | Employee Service dependency failure or integration unavailable, depending on the failure path. |

The global exception handler returns structured error payloads with an application error code and message.

---

## 10. Configuration

| Environment Variable | Default / Description |
| :--- | :--- |
| `PAYROLL_SERVER_PORT` | `8084` |
| `PAYROLL_DB_URL` | `jdbc:postgresql://localhost:5432/hrms_payroll` |
| `PAYROLL_DB_USER` | PostgreSQL username (default in YAML: `payroll_user`). |
| `PAYROLL_DB_PASSWORD` | PostgreSQL password (default in YAML is a development placeholder; override it). |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8081/realms/hrms` |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` |
| `PAYROLL_EVENTS_TOPIC` | `hrms.payroll.events` |
| `LEAVE_EVENTS_TOPIC` | `hrms.leave.events` |
| `ATTENDANCE_EVENTS_TOPIC` | `hrms.attendance.events` |
| `PAYROLL_KAFKA_CONSUMER_GROUP` | `payroll-service` |
| `EMPLOYEE_SERVICE_BASE_URL` | `http://localhost:8080` |
| `EMPLOYEE_SERVICE_CONNECT_TIMEOUT` | `3s` |
| `EMPLOYEE_SERVICE_READ_TIMEOUT` | `10s` |
| `PAYROLL_OUTBOX_POLL_INTERVAL` | `1000` milliseconds |

Flyway manages the Payroll schema. Hibernate is configured with `ddl-auto: validate`. Keep secrets in an ignored local environment file or a secret manager; never commit real credentials.

---

## 11. Build and Run

Requirements:
- Java 21
- PostgreSQL database `hrms_payroll`
- Kafka broker
- Keycloak realm `hrms`
- Employee Service reachable at the configured base URL

```bash
cd backend/payroll-service

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"

./mvnw clean package
./mvnw spring-boot:run
```

For the local HRMS setup, the project environment file can be loaded without printing its contents:

```bash
set -a
source ../../infrastructure/.env
set +a
export EMPLOYEE_SERVICE_BASE_URL=http://localhost:8080
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
export PAYROLL_SERVER_PORT=8084
```

### Health check

```bash
curl -i http://localhost:8084/actuator/health
```

---

## 12. Important Integration and Production Notes

- Payroll owns `hrms_payroll`; it must never query Employee or Leave databases directly.
- Employee information is retrieved through Employee Service REST endpoints and stored as a payslip snapshot for historical display.
- Leave and attendance data is maintained as a local projection fed by Kafka.
- The current Leave Service event format does not expose leave type or paid/unpaid state in `LeaveApprovedEvent`; approved unpaid leave is therefore not deductible in the current adapter.
- The current attendance event carries a single absence date, not a multi-day date range.
- The calculation model is academic and must not be represented as legally compliant payroll without statutory tax, social-security and labor-rule implementation.
- `SENT` is the internal published payslip state; actual email or external delivery requires a separately verified notification integration.
- The December 2026 payroll test used synthetic data and successfully exercised creation, calculation, payslip generation, validation, publication and PDF download. It is not a real salary payment.
