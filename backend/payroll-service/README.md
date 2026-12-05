# Payroll Service

**Service:** `payroll-service`
**Base package:** `com.hrms.payroll`
**Runtime:** Java 21 / Spring Boot 4.1.3
**Database:** PostgreSQL (`hrms_payroll`)
**Kafka output topic:** `hrms.payroll.events`
**Default port:** `8084`

This service owns salary records, payroll processing and immutable payslip snapshots. It never reads or writes Employee Service or Leave Service databases. Employee and leave references are external IDs and event projections, not cross-service JPA relationships.

## REST endpoint catalogue

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/salaries` | HR_ADMIN |
| GET | `/api/salaries` | HR_ADMIN |
| GET | `/api/salaries/{id}` | HR_ADMIN |
| GET | `/api/salaries/employee/{employeeId}` | HR_ADMIN or owning EMPLOYEE |
| PUT | `/api/salaries/{id}` | HR_ADMIN |
| PATCH | `/api/salaries/{id}/status` | HR_ADMIN |
| POST | `/api/payrolls` | HR_ADMIN |
| GET | `/api/payrolls` | HR_ADMIN |
| GET | `/api/payrolls/{id}` | HR_ADMIN |
| POST | `/api/payrolls/{id}/calculate` | HR_ADMIN |
| POST | `/api/payrolls/{id}/validate` | HR_ADMIN |
| POST | `/api/payrolls/{id}/publish` | HR_ADMIN |
| GET | `/api/payrolls/{id}/employees` | HR_ADMIN |
| GET | `/api/payslips/me` | EMPLOYEE |
| GET | `/api/payslips/{id}` | HR_ADMIN or owning EMPLOYEE |
| GET | `/api/payslips/{id}/download` | HR_ADMIN or owning EMPLOYEE |
| GET | `/api/employees/{employeeId}/payslips` | HR_ADMIN |

Swagger UI: `/swagger-ui.html`
OpenAPI JSON: `/v3/api-docs`
Health: `/actuator/health`

Salary administration and payroll-run routes are HR_ADMIN-only because the agreed role catalogue has HR_ADMIN, MANAGER, EMPLOYEE and CANDIDATE; it does not define a separate PAYROLL_ADMIN role. The employee-salary lookup permits an EMPLOYEE only when the requested employeeId matches their own Employee Service identity. An employee can only view or download their own payslip. The HR_ADMIN check is enforced by Spring Security, and ownership is checked against Employee Service for individual payslip access.

## Domain model

- `Salary`: `id`, `employeeId`, `baseSalary`, `startDate`, `endDate`, plus currency, status and audit timestamps.
- `PayrollRun`: one run per `YearMonth` period, with DRAFT → CALCULATED → VALIDATED → PUBLISHED lifecycle and totals.
- `Payslip`: employee and payroll-run IDs, period, gross salary, bonuses, deductions, absence deductions, net salary, generation time, status and a frozen employee snapshot.
- `PayslipStatus`: `DRAFT`, `GENERATED`, `VALIDATED`, `SENT`.
- Money is `BigDecimal` in Java and `NUMERIC` in PostgreSQL. Periods use `YearMonth` and serialize as `YYYY-MM`.

A payslip is generated once from the employee and salary data for that period. Reading or downloading it uses the stored snapshot and never recalculates it from current Employee Service data.

## Employee Service integration (REST)

`EMPLOYEE_SERVICE_BASE_URL` defaults to `http://localhost:8080`.

Payroll Service calls:
- `GET /api/employees/{employeeId}` to validate that an employee exists and to obtain the employee snapshot when a salary is created or a payroll is calculated.
- `GET /api/employees/me` to resolve the authenticated employee for `/api/payslips/me` and ownership checks.

The caller's Keycloak bearer JWT is forwarded to Employee Service. Therefore the same role/resource permissions apply at the owning service. HR_ADMIN performs payroll administration; EMPLOYEE uses `/me` for their own payslips. Payroll does not connect to the Employee database and stores only the employee ID plus a minimal snapshot needed for historical payslip display.

When Payroll runs directly on the host, the default URL is `http://localhost:8080`. When it runs in Docker Compose, set `EMPLOYEE_SERVICE_BASE_URL` to the Employee Service Compose DNS name (for example, `http://employee-service:8080`) and set `KAFKA_BOOTSTRAP_SERVERS` to the Kafka Compose DNS address (for example, `hrms-kafka:9092`). Use the exact service names in the root Compose file.

## Leave & Attendance integration (Kafka consumer)

Payroll consumes the common event envelope from `LEAVE_EVENTS_TOPIC` (default `hr.leave.events`). Configure this value to exactly match the topic chosen by the Leave & Attendance owner.

The consumer currently handles:
- `leave.approved` or `LeaveApproved`
- `absence.validated` or `AbsenceValidated`
- `leave.cancelled` / `LeaveCancelled`
- `absence.cancelled` / `AbsenceCancelled`

For an approved leave or validated absence, the `data` object must contain:

```json
{
  "leaveId": 41,
  "employeeId": 15,
  "startDate": "2026-11-12",
  "endDate": "2026-11-13",
  "paid": false,
  "deductionEligible": true
}
```

Use `absenceId` instead of `leaveId` for an absence record. `recordId` or `id` are accepted alternatives. `startDate` and `endDate` are inclusive ISO dates; for a single-day absence they can be the same date. `paid` is required and distinguishes paid from unpaid leave/absence. `deductionEligible` is optional and defaults to `!paid`. The envelope must include UUID `eventId`, `eventType`, `eventVersion`, UTC `occurredAt`, `producer`, `correlationId` and `data`.

A cancellation event needs the same source ID (`leaveId` or `absenceId`) and disables that source record in Payroll's local projection. Events are upserted by `(sourceType, sourceRecordId)` and carry the common `eventId`, so re-delivery does not create duplicate absence records. Invalid messages are retried and routed to `<leave-events-topic>.DLT`.

**Required coordination with Person 3:** Leave & Attendance must publish `leave.approved` and `absence.validated` events using the data contract above, including the `paid` flag. The team agreement already identifies `leave.approved` as consumed by Payroll; the `absence.validated` event is the additional event needed to cover validated attendance absences. The exact topic and payload must be agreed with that service before end-to-end testing.

## Simplified academic calculation rule

- Base salary is a monthly amount and is prorated by eligible calendar days when a salary starts or ends during a month. Multiple non-overlapping salary records for the same employee in one month are treated as separate effective-date slices.
- Gross salary = total prorated base salary across effective-date slices + bonuses.
- Unpaid absence deduction = monthly base salary ÷ number of calendar days in the month × distinct unpaid, deduction-eligible calendar days overlapping that month.
- Net salary = gross salary − other deductions − unpaid absence deductions.
- Paid leave is retained in the absence projection but does not reduce pay.
- Overlapping leave/absence dates are counted once per employee and payroll period.

This is an explicitly simplified academic rule, not a claim of compliance with statutory payroll/tax calculations. Holiday calendars, working-day policies, tax/social-security calculations and configurable deduction policies can be added when the business rules are agreed.

## Event publication

All events use this envelope:

```json
{
  "eventId": "uuid",
  "eventType": "SalaryCreated",
  "eventVersion": 1,
  "occurredAt": "2026-11-27T20:00:00Z",
  "producer": "payroll-service",
  "correlationId": "uuid",
  "data": {}
}
```

The publisher emits `SalaryCreated`, `SalaryUpdated`, `SalaryStatusChanged`, `PayrollRunStarted`, `PayrollCalculated`, `PayslipGenerated`, `PayrollValidated`, `PayrollPublished` and `PayslipPublished` on `hrms.payroll.events`. Required payload fields from the Payroll contract are included. The `X-Correlation-ID` request header is propagated into the envelope; when omitted, Payroll generates a UUID.

## Configuration

Set these environment variables (use your ignored local `.env`, never commit it):
- `PAYROLL_DB_URL` (default `jdbc:postgresql://localhost:5432/hrms_payroll`)
- `PAYROLL_DB_USER`
- `PAYROLL_DB_PASSWORD`
- `PAYROLL_SERVER_PORT` (default `8084`)
- `KEYCLOAK_ISSUER_URI` (default `http://localhost:8081/realms/hrms`)
- `KAFKA_BOOTSTRAP_SERVERS` (default `localhost:9092`)
- `PAYROLL_EVENTS_TOPIC` (default `hrms.payroll.events`)
- `LEAVE_EVENTS_TOPIC` (default `hr.leave.events`)
- `EMPLOYEE_SERVICE_BASE_URL` (default `http://localhost:8080`)

Flyway creates the Payroll-owned schema. Hibernate is set to `ddl-auto: validate`. The generator creates a standalone Maven Wrapper for Payroll, reusing the committed wrapper from `feature/employee-service-foundation` when that branch is not merged into develop.

## Known project agreement discrepancy

The shared team agreement document says MySQL, while the Payroll-specific implementation brief and this local HRMS setup specify PostgreSQL. This Payroll implementation follows your explicit Payroll Service contract and the currently configured local PostgreSQL environment (`hrms_payroll`). The team agreement document instead specifies MySQL for all services. This is a real architecture decision to reconcile with the team before merging; do not silently switch this service to MySQL.

## Build and run

```bash
cd backend/payroll-service
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
./mvnw clean package
./mvnw spring-boot:run
```


## Reliability and historical-data corrections

- `PUT /api/salaries/{id}` now creates a new effective-dated salary slice. The prior active salary record is retained and, when necessary, closed on the day before the new slice starts. The response ID is the new salary record ID. The requested `startDate` must be later than the prior record's start date.
- Reactivating a salary record checks for overlapping active salary periods.
- Payroll calculation rejects overlapping salary slices, negative adjustments, duplicate adjustments, and adjustments for employees who are not included as active employees in the run.
- `PayrollAdjustment` validation cascades from the calculation request.
- The Employee Service `positionTitle` field is mapped into the payslip employee snapshot.
- Employees can see only `SENT` payslips. HR_ADMIN can inspect non-published payslips; MANAGER is not granted salary/payslip permissions by this service.
- Leave/absence projections use the source event `occurredAt` timestamp. Older or duplicate events are ignored. Cancellation tombstones prevent a delayed older approval event from reactivating a cancelled source record.
- Payroll domain events are first committed to the `outbox_events` table in the same transaction as the business change. A scheduled dispatcher publishes them to Kafka with retry/backoff. Delivery is at-least-once: downstream consumers must deduplicate using the envelope `eventId`.
- Flyway V2 adds the outbox and event-ordering columns while keeping V1 immutable.
