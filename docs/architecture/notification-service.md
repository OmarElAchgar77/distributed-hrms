# 📩 Notification Service

Le **Notification Service** est un microservice chargé de générer, distribuer et tracer les notifications de la plateforme RH (SIRH). Il agit à la fois comme **consommateur d'événements asynchrone** (via Apache Kafka) et comme **API REST sécurisée** permettant aux employés, managers et administrateurs RH de consulter et gérer leurs notifications.

---

## 🛠️ Stack Technique

* **Langage & Framework :** Java 25 / Spring Boot 4.1.0
* **Sécurité :**
    * **Resource Server (JWT) :** Validation des jetons entrants et contrôle d'accès par rôles (`EMPLOYEE`, `MANAGER`, `HR_ADMIN`).
    * **OAuth2 Client (`client_credentials`) :** Récupération automatique de jetons Keycloak (`TokenService`) et injection via intercepteur pour les appels sortants vers `employee-service`.
* **Messagerie Asynchrone :** Apache Kafka (Group ID : `notification-service-group`)
* **Base de données & Migrations :** MySQL / Flyway (`db/migration`)
* **Résilience :** Resilience4j (Circuit Breaker & Fallback sur `EmployeeClientService`)
* **Tests & Mocks :** WireMock

---

## 📨 Événements Kafka Consommés

Le service écoute 4 topics principaux sous le groupe de consommateurs **`notification-service-group`** :

### 1. Recrutement (`hr.recruitment.events`)
Géré par `RecruitmentEventConsumer` (format enveloppe JSON avec `eventType` et `payload`) :
* `application.submitted` : Nouvelle candidature soumise.
* `application.status.changed` : Changement de statut d'une candidature.
* `application.accepted` : Candidature acceptée.

### 2. Congés, Soldes & Présences (`HrmsEventConsumer`)
* **Topic `hrms.leave.events` :**
    * `LeaveRequestedEvent` : Demande de congé créée.
    * `LeaveApprovedEvent` : Demande de congé approuvée.
    * `LeaveRejectedEvent` : Demande de congé rejetée.
    * `LeaveCancelledEvent` : Demande de congé annulée.
* **Topic `hrms.leave-balance.events` :**
    * `LeaveBalanceUpdatedEvent` : Mise à jour du solde de congés.
* **Topic `hrms.attendance.events` :**
    * `AbsenceRecordedEvent` : Enregistrement d'une absence.

---

## 🌐 Endpoints API REST

Tous les endpoints ci-dessous nécessitent un jeton JWT valide avec l'une des autorités suivantes : `EMPLOYEE`, `MANAGER` ou `HR_ADMIN`.

### Gestion des Notifications (`/api/notifications`)

| Méthode | Endpoint | Description | Réponse |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/notifications/me` | Récupère les notifications paginées de l'utilisateur connecté (triées par date décroissante) | `200 OK` (`Page<NotificationResponse>`) |
| `GET` | `/api/notifications` | Liste filtrée selon le rôle (`HR_ADMIN` : tout, `MANAGER` : équipe, `EMPLOYEE` : soi-même) | `200 OK` (`Page<NotificationResponse>`) |
| `GET` | `/api/notifications/{id}` | Récupère le détail d'une notification spécifique | `200 OK` (`NotificationResponse`) |
| `GET` | `/api/notifications/unread-count` | Retourne le nombre de notifications non lues de l'utilisateur | `200 OK` (`UnreadCountResponse`) |
| `PATCH` | `/api/notifications/{id}/read` | Marque une notification spécifique comme lue | `200 OK` (`NotificationResponse`) |
| `PATCH` | `/api/notifications/read-all` | Marque toutes les notifications de l'utilisateur comme lues | `204 No Content` |
| `DELETE` | `/api/notifications/{id}` | Supprime une notification | `204 No Content` |


---

## ⚙️ Variables d'Environnement Requises

Assurez-vous que ces variables sont définies dans votre environnement ou dans `services/docker-compose.services.yml` :

| Variable                       | Description                                                         | Exemple                                                                |
|:-------------------------------|:--------------------------------------------------------------------|:-----------------------------------------------------------------------|
| `KEYCLOAK_JWK_URI`             | URL des clés publiques Keycloak (pour valider les tokens entrants)  | `http://localhost:8080/realms/mon-realm/protocol/openid-connect/certs` |
| `KEYCLOAK_TOKEN_URI`           | URL d'obtention de token Keycloak (pour appeler `employee-service`) | `http://localhost:8080/realms/mon-realm/protocol/openid-connect/token` |
| `KEYCLOAK_CLIENT_SECRET`(.env) | Secret du client `notification-service-client`                      | `votre-secret-keycloak`                                                |

---
!!!!!!!!!!
Secrets de dev : `dev-secret-employee`, `dev-secret-leave`, `dev-secret-payroll`, `dev-secret-recruitment`.

   *Les migrations **Flyway** (`V2__alter_notification_type.sql`, etc.) s'exécutent automatiquement au démarrage.*
