# Leave & Attendance Service — API Documentation (`leave-service`)

* **Base URL (Local):** `http://localhost:8085`
* **Swagger UI:** `http://localhost:8085/swagger-ui.html`
* **OpenAPI Spec:** `docs/api/leave-service-openapi.yaml`
* **Authentication:** Bearer Token (Keycloak JWT) required on all `/api/**` endpoints.

---

## 1. Leave Requests (`leave-request-controller`)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/leaves` | `EMPLOYEE`, `MANAGER`, `HR_ADMIN` | Submit a new leave request (`PENDING`). |
| `GET` | `/api/leaves` | `EMPLOYEE` (own), `MANAGER` (team + own), `HR_ADMIN` (all) | List paginated leave requests according to role scope. |
| `GET` | `/api/leaves/me` | `EMPLOYEE`, `MANAGER`, `HR_ADMIN` | List paginated leave requests for the authenticated user. |
| `GET` | `/api/leaves/{id}` | `EMPLOYEE` (own), `MANAGER` (team + own), `HR_ADMIN` (all) | Get details of a specific leave request. |
| `POST` | `/api/leaves/{id}/approve` | `MANAGER` (team), `HR_ADMIN` | Approve a pending leave request, deduct balance, and create a justified absence. |
| `POST` | `/api/leaves/{id}/reject` | `MANAGER` (team), `HR_ADMIN` | Reject a pending leave request with a mandatory reason. |
| `POST` | `/api/leaves/{id}/cancel` | `EMPLOYEE`, `MANAGER`, `HR_ADMIN` (own only) | Cancel own `PENDING` leave request. |

### Payload Examples (`LeaveRequest`)
* **`POST /api/leaves` (Request Body):**
  ```json
  {
    "startDate": "2026-12-10",
    "endDate": "2026-12-12",
    "leaveType": "ANNUAL",
    "reason": "Congés annuels"
  }
  ```
* **`POST /api/leaves/{id}/reject` (Request Body):**
  ```json
  "Charge de travail élevée sur cette période"
  ```

---

## 2. Leave Balances (`leave-balance-controller`)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/leave-balances/me` | `EMPLOYEE`, `MANAGER`, `HR_ADMIN` | Get current year's leave balance and adjustment history for the authenticated user. |
| `GET` | `/api/leave-balances/{employeeId}` | `MANAGER` (team), `HR_ADMIN` | Get current year's leave balance for a specific employee. |
| `POST` | `/api/leave-balances/{employeeId}/adjustments` | `HR_ADMIN` | Add or deduct days from an employee's annual entitlement with an audit reason. |

### Payload Example (`LeaveBalance`)
* **`POST /api/leave-balances/{employeeId}/adjustments` (Request Body):**
  ```json
  {
    "variation": 2.0,
    "reason": "Récupération jours fériés travaillés"
  }
  ```

---

## 3. Attendance (`attendance-controller`)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/attendance/check-in` | `EMPLOYEE`, `MANAGER`, `HR_ADMIN` | Record daily check-in timestamp (`Africa/Casablanca`). |
| `POST` | `/api/attendance/check-out` | `EMPLOYEE`, `MANAGER`, `HR_ADMIN` | Record daily check-out timestamp and compute total `workDuration` in hours. |
| `GET` | `/api/attendance/me` | `EMPLOYEE`, `MANAGER`, `HR_ADMIN` | List paginated attendance records for the authenticated user. |
| `GET` | `/api/attendance` | `MANAGER` (team), `HR_ADMIN` (all) | List paginated attendance records (supports optional `date` and `employeeId` query filters). |
| `GET` | `/api/attendance/{employeeId}` | `MANAGER` (team), `HR_ADMIN` | List paginated attendance records for a specific employee. |

---

## 4. Absences (`absence-controller`)

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/absences/my-absences` | `EMPLOYEE`, `MANAGER`, `HR_ADMIN` | List paginated absences for the authenticated user. |
| `GET` | `/api/absences` | `MANAGER` (team), `HR_ADMIN` (all) | List paginated absences according to role scope. |
| `GET` | `/api/absences/{id}` | `EMPLOYEE` (own), `MANAGER` (team + own), `HR_ADMIN` (all) | Get details of a specific absence. |
| `PATCH` | `/api/absences/{id}/justification` | `EMPLOYEE` (own), `HR_ADMIN` | Submit or update the justification text for an absence. |

### Payload Example (`Absence`)
* **`PATCH /api/absences/{id}/justification` (Request Body):**
  ```json
  {
    "justification": "Certificat médical envoyé au service RH"
  }
  ```

---

## 5. Pagination & Standard Error Codes

* **Pagination Query Params:** `?page=0&size=10&sort=requestDate,desc`
* **HTTP Status Codes:**
  * `200 OK` : Request succeeded.
  * `400 Bad Request` : Validation error (invalid dates, blank reason, overlapping leave).
  * `401 Unauthorized` : Missing or expired Keycloak JWT token.
  * `403 Forbidden` : Insufficient role or attempt to access data outside authorized scope/team.
  * `404 Not Found` : Resource ID or leave balance does not exist.
  * `409 Conflict` : Concurrent update conflict (`OptimisticLockingFailureException`) or duplicate record (`check-in` already recorded).
  * `503 Service Unavailable` : `employee-service` is unreachable (Resilience4j Circuit Breaker open).
