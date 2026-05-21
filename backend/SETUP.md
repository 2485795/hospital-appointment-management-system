# HAMS Platform — Setup Guide

Hospital Appointment Management System. Multi-module Spring Boot microservices project with Eureka service discovery, API gateway, JWT authentication, and OpenFeign inter-service calls.

This document walks through getting the project running on a fresh developer machine.

---

## 1. Prerequisites

Install the following before unzipping the project. Versions listed were used during development.

| Tool | Version | Download |
|---|---|---|
| JDK | 21 (LTS) | https://adoptium.net |
| Maven | 3.9+ | https://maven.apache.org/download.cgi |
| MySQL Server | 8.0+ | https://dev.mysql.com/downloads/mysql/ |
| MySQL Workbench | latest | https://dev.mysql.com/downloads/workbench/ |
| Eclipse IDE for Enterprise Java | 2024-06+ | https://www.eclipse.org/downloads/packages/ |
| Postman | latest | https://www.postman.com/downloads/ |

### Verify installs

Open a terminal and confirm:

    java -version       # should print 21.x.x
    mvn -v              # should print Apache Maven 3.9.x
    mysql --version     # should print 8.0.x

---

## 2. Import the project into Eclipse

1. Unzip the project archive to a path without spaces (for example, `C:\workspace\hams-platform-integrated`).
2. Launch Eclipse and choose a workspace folder.
3. **File → Import → Maven → Existing Maven Projects**.
4. Set the root directory to the unzipped folder.
5. Eclipse will list nine modules. Leave all selected and click **Finish**.
6. Wait for the background build and Maven dependency resolution to complete (2–5 minutes on first import).

If the Problems view reports "Missing artifact" errors:

    Right-click any project → Select all (Ctrl+A) → Right-click → Maven → Update Project
    Check: Force Update of Snapshots/Releases
    Check: Update project configuration from pom.xml
    Click OK

---

## 3. Create MySQL databases

Each service owns a dedicated schema. Open MySQL Workbench (or the `mysql` CLI) and run:

    CREATE DATABASE IF NOT EXISTS hams;
    CREATE DATABASE IF NOT EXISTS hams_appointment_db;
    CREATE DATABASE IF NOT EXISTS hams_doctor_schedule;
    CREATE DATABASE IF NOT EXISTS hams_notification;
    CREATE DATABASE IF NOT EXISTS hams_profile;

### Database credentials

The `application.properties` file for each service uses the following defaults:

| Service | Database | Username | Password |
|---|---|---|---|
| hams-auth | `hams` | `hams_user` | `Hams@Dev2024` |
| hams-medical | `hams` | `hams_user` | `Hams@Dev2024` |
| appointment-scheduling-service | `hams_appointment_db` | `root` | `root` |
| doctor-schedule-service | `hams_doctor_schedule` | `root` | `root` |
| notification-service | `hams_notification` | `root` | `root` |
| profile-management-service | `hams_profile` | `root` | `root` |

If your local MySQL uses different credentials, either:

- Update the `spring.datasource.username` / `spring.datasource.password` lines in each service's `application.properties`, or
- Create a MySQL user matching the defaults:

      CREATE USER 'hams_user'@'localhost' IDENTIFIED BY 'Hams@Dev2024';
      GRANT ALL PRIVILEGES ON hams.* TO 'hams_user'@'localhost';
      FLUSH PRIVILEGES;

Schemas are populated automatically by Hibernate's `ddl-auto=update` on first run.

---

## 4. Project layout

    hams-platform-integrated/
    ├── pom.xml                          Parent POM (Spring Boot 3.2.0, Spring Cloud 2023.0.1)
    ├── hams-discovery/                  Eureka Server — port 8761
    ├── hams-common/                     Shared library (SecurityConfig, HeaderAuthFilter, UserRole)
    ├── hams-auth/                       Authentication & JWT issuance — port 8081
    ├── hams-gateway/                    Spring Cloud Gateway — port 8083
    ├── hams-medical/                    Medical history & documents — port 8082
    ├── appointment-scheduling-service/  Appointment booking — port 9091
    ├── doctor-schedule-service/         Doctor slot management — port 9092
    ├── notification-service/            Email & in-app notifications — port 8085
    ├── profile-management-service/      Patient & doctor profiles — port 9093
    ├── HAMS-Postman-Collection.json     Postman collection for end-to-end testing
    └── SETUP.md                         This file

---

## 5. Running the services

Services must be started in a specific order so that Eureka is up before any client attempts to register.

**Start order:**

1. `HamsDiscoveryApplication` (port 8761)
2. `HamsAuthApplication` (8081)
3. `HamsMedicalApplication` (8082)
4. `DoctorScheduleServiceApplication` (9092)
5. `ProfileManagementApplication` (9093)
6. `AppointmentSchedulingModuleApplication` (9091)
7. `NotificationServiceApplication` (8085)
8. `HamsGatewayApplication` (8083) — must be last

### Running from Eclipse

For each main class above, right-click the `.java` file and choose **Run As → Java Application**. Wait until the service prints `Started XApplication in N seconds` before starting the next.

Tip: to avoid repeating this, create a Launch Group (**Run → Run Configurations → Launch Group**) that triggers all eight in order with 10-second delays between entries.

### Running from the command line

From the project root:

    mvn -pl hams-discovery spring-boot:run
    mvn -pl hams-auth spring-boot:run
    mvn -pl hams-medical spring-boot:run
    # ...and so on, one terminal per service

### Verification

Open http://localhost:8761 in a browser. Under **Instances currently registered with Eureka** you should see seven applications, each showing status `UP`:

    HAMS-AUTH
    HAMS-MEDICAL
    HAMS-GATEWAY
    APPOINTMENT-SERVICE
    DOCTOR-SCHEDULE-SERVICE
    NOTIFICATION-SERVICE
    PROFILE-MANAGEMENT-SERVICE

Each registers its address as `localhost:<port>`.

---

## 6. Running the unit tests

From the project root:

    mvn clean test

Each module has JUnit 5 + Mockito unit tests covering services, controllers, and Feign clients. `mvn test` should complete with `BUILD SUCCESS`.

To run tests for a single module:

    mvn -pl appointment-scheduling-service test

---

## 7. API documentation (Swagger / OpenAPI)

Each service exposes Swagger UI at its own port while running. Once services are up, open any of the following in a browser:

| Service | Swagger UI |
|---|---|
| hams-auth | http://localhost:8081/swagger-ui.html |
| hams-medical | http://localhost:8082/swagger-ui.html |
| hams-gateway | http://localhost:8083/swagger-ui.html |
| notification-service | http://localhost:8085/swagger-ui.html |
| appointment-service | http://localhost:9091/swagger-ui.html |
| doctor-schedule-service | http://localhost:9092/swagger-ui.html |
| profile-management-service | http://localhost:9093/swagger-ui.html |

Raw OpenAPI JSON is at `<host>/v3/api-docs` on each port.

---

## 8. End-to-end testing with Postman

A Postman collection is included in the project root: `HAMS-Postman-Collection.json`.

### Import

1. Open Postman.
2. **File → Import** → drop the JSON file.
3. The collection `HAMS Platform` will appear in the left sidebar.

### Collection variables

Three role-scoped JWT tokens are stored as collection variables. They are populated automatically when the corresponding Login requests run:

| Variable | Populated by |
|---|---|
| `jwtPatient` | Authentication → Login as patient |
| `jwtDoctor` | Authentication → Login as doctor |
| `jwtAdmin` | Authentication → Login as admin |

Every other request in the collection references the appropriate variable, so no manual token copy-pasting is required.

### Execution order (first run)

Run the folders top-to-bottom:

1. **Authentication** — Register the three users once, then Login. Tokens are captured.
2. **Profile Management** — Admin creates a specialisation; patient and doctor create their profiles.
3. **Doctor Schedule** — Doctor creates consultation slots.
4. **Appointments** — Patient books, reschedules, and cancels.
5. **Medical History** — Doctor records a visit, updates, and admin deletes.
6. **Notifications** — Read notifications generated by the booking flow.

After the first run, the users already exist; skip to **Login as …** to repopulate the tokens.

### What to expect

- `Book appointment` returns `201 Created` with a message of the form:
  `Appointment booked successfully with Dr. Smith. Appointment ID: 1, Appointment Time: 10:00`
- `Book already-taken slot` returns `409 Conflict` with `This slot is not available. Please book another slot.`
- `Book with non-existent slot` returns `409 Conflict` with the same message.
- Negative-test requests (for example, `Create slot with patient token`) return `403 Forbidden`, demonstrating role-based access control.

---

## 9. Architecture summary

### Request flow

    Client (Postman / Browser)
        │
        ▼
    API Gateway (8083)
        ├── Validates JWT (using hams-auth's secret)
        ├── Extracts claims into headers:
        │     X-Auth-User-Id, X-Auth-Role, X-Auth-Email, X-Internal-Gateway
        └── Routes via lb://<service-name>  (Eureka-resolved)
            │
            ▼
    Downstream Service
        ├── HeaderAuthFilter (from hams-common) verifies X-Internal-Gateway header
        ├── Builds Authentication with role authority
        └── @PreAuthorize on controller methods enforces role policy

### Service-to-service calls

    appointment-service ──Feign──> doctor-schedule-service   (slot availability, book, cancel)
    appointment-service ──Feign──> notification-service      (notify on book / reschedule / cancel)
    notification-service ──Feign──> profile-management-service  (resolve patient / doctor details)
    hams-medical ──────Feign──> hams-auth                    (user identity lookups)

A `FeignConfig` class in `appointment-scheduling-service` and `notification-service` adds the `X-Internal-Gateway` header and forwards the caller's identity headers on every outbound call, so downstream services accept inter-service requests.

### Security model

- `hams-auth` issues JWTs (HS256, 24-hour expiry).
- Gateway is the only external entry point; it validates JWTs and stamps identity headers.
- Downstream services trust only requests carrying `X-Internal-Gateway: hams-gateway`.
- Direct access to downstream ports from outside is rejected with `401 Direct access forbidden`.

### Externalised configuration

Eureka properties use `${ENV_VAR:default}` syntax so the same artifact runs in multiple environments. Defaults target local development; production overrides via environment variables:

| Variable | Default | Production example |
|---|---|---|
| `EUREKA_URL` | `http://localhost:8761/eureka/` | `http://eureka.prod.internal:8761/eureka/` |
| `EUREKA_HOSTNAME` | `localhost` | (leave unset; `EUREKA_PREFER_IP=true` picks pod IP) |
| `EUREKA_PREFER_IP` | `false` | `true` |
| `MAIL_PASSWORD` | `change-me` | real SMTP app password |

---

## 10. Troubleshooting

**"Port already in use" on startup**
Previous service instance is still running. Kill lingering `java.exe` / `javaw.exe` processes in Task Manager (Windows) or `lsof -ti:<port> | xargs kill` (macOS/Linux).

**"Unknown database" or "Communications link failure"**
MySQL is not running, or the required schemas were not created. Revisit section 3.

**"FeignClient cannot be resolved to a type" in Eclipse**
Dependencies not loaded. Right-click all projects → Maven → Update Project → tick **Force Update**.

**"Missing artifact …" across many dependencies**
Eclipse's Maven is offline or pointing to the wrong local repository.

- Window → Preferences → Maven → uncheck **Offline**.
- Window → Preferences → Maven → **User Settings** → confirm Local Repository is `~/.m2/repository`.
- Delete any `*.lastUpdated` files under `~/.m2/repository` to force re-download.
- Maven → Update Project with Force Update.

**Service logs repeated "Connection refused: localhost:8761"**
Eureka server isn't running. Start `HamsDiscoveryApplication` first, then the client services register automatically within 30 seconds.

**Postman requests return 403 Forbidden**
The request is using the wrong role's JWT. Re-run the Login folder, then retry — each request pins the correct token via its `Authorization` → Bearer setting.

**Postman requests return 401 "Direct access forbidden"**
You're calling a downstream service directly (e.g., `localhost:9091`) instead of through the gateway. Use `{{gateway}}` (port 8083) as the base URL.

---

## 11. Module inventory

| Module | Purpose | Dependencies | Tests |
|---|---|---|---|
| hams-discovery | Eureka service registry | `spring-cloud-starter-netflix-eureka-server` | Context load |
| hams-common | Shared security (`SecurityConfig`, `HeaderAuthFilter`, `UserRole`) | `spring-security` | — |
| hams-auth | User registration, login, JWT issuance | JJWT, Spring Security, JPA | `AuthServiceTest`, `JwtUtilTest`, `AuthControllerTest` |
| hams-gateway | Request routing, global JWT filter | Spring Cloud Gateway (WebFlux) | `JwtAuthenticationFilterTest` |
| hams-medical | Medical history, document upload | JPA, OpenFeign, hams-common | `MedicalHistoryServiceTest`, `AuthClientTest` |
| appointment-scheduling-service | Appointment booking & lifecycle | JPA, OpenFeign, hams-common | `AppointmentServiceImplTest` (14 cases) |
| doctor-schedule-service | Slot management | JPA, hams-common | `SlotServiceImplTest`, context load |
| notification-service | Email & in-app notifications | JPA, OpenFeign, Spring Mail, Resilience4j | `NotificationServiceTest`, `ProfileClientFallbackTest` |
| profile-management-service | Patient & doctor profiles | JPA, OpenFeign, hams-common | `DoctorProfileServiceTest`, `PatientProfileServiceTest`, context load |

All modules use Lombok for boilerplate reduction, springdoc-openapi for API documentation, and JUnit 5 + Mockito for unit testing.

---

## 12. Contact

For setup issues or questions, contact the original author.
