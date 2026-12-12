# SIGIR API Audit Trail Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Persist and expose SIGIR API login and business-write events, then replace the audit page's sample rows with the real paginated event feed.

**Architecture:** Add a portable Flyway migration and JPA model for structured audit events, with a PostgreSQL-only trigger migration enforcing append-only behavior. Record events explicitly at the existing authentication and business mutation boundaries so audit failures participate in the mutation transaction; expose a role-restricted paginated query and render it through the existing same-origin `ApiClient`.

**Tech Stack:** Java 17, Spring Boot 3.3.3, Spring Data JPA, Spring Security, Flyway, PostgreSQL 15, H2 PostgreSQL mode, JUnit 5, Mockito, Testcontainers, vanilla JavaScript.

**Spec:** `docs/superpowers/specs/2026-12-11-api-audit-trail-design.md`

## Global Constraints

- The event types are `LOGIN_SUCCESS`, `LOGIN_FAILURE`, `LOGOUT`, `PASSWORD_CHANGED`, `USER_CREATED`, `INCIDENT_CREATED`, `INCIDENT_AUTO_CREATED`, `INCIDENT_CATEGORY_CREATED`, `INCIDENT_STATUS_CHANGED`, `ENTITY_CREATED`, and `SFT_REPORT_GENERATED`.
- Never persist passwords, password hashes, session tokens, complete HTTP bodies, or unbounded error traces.
- Persist client IP only for authentication events; use `HttpServletRequest.getRemoteAddr()` and do not trust `X-Forwarded-For`.
- Login must not establish a session if its audit event cannot be saved. Logout must invalidate the session even if saving its event fails.
- A business mutation and its audit event share one transaction; failure to save either must roll back both.
- Only `ADMIN` and `AUDITOR` can read `GET /api/v1/auditoria`; default page size is 50, maximum is 100, newest events first.
- `V2__create_audit_events.sql` must run on H2 and PostgreSQL. The append-only trigger belongs only in `db/vendor/postgresql`, outside the common migration root.
- Do not apply migrations to the persistent SIGIR database or deploy as part of this implementation.
- No automatic retention or purge is included. Retention for email addresses and authentication IPs must be decided before production.

## File Map

| File | Responsibility |
| --- | --- |
| `03_BACKEND_SPRINGBOOT/src/main/resources/db/migration/V2__create_audit_events.sql` | Portable `audit_events` table and indexes |
| `03_BACKEND_SPRINGBOOT/src/main/resources/db/vendor/postgresql/V3__audit_events_append_only.sql` | PostgreSQL trigger preventing update/delete |
| `03_BACKEND_SPRINGBOOT/src/main/resources/application.yml` | Flyway base and PostgreSQL-specific migration locations |
| `03_BACKEND_SPRINGBOOT/src/main/resources/application-local.yml` | H2 profile restricted to portable migrations |
| `03_BACKEND_SPRINGBOOT/src/test/resources/application.yml` | H2 tests restricted to portable migrations |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/entity/AuditEvent.java` | Persisted event entity |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/enums/AuditEventType.java` | Allowed event types |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/enums/AuditEventOutcome.java` | `SUCCESS` / `FAILURE` |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/repository/AuditEventRepository.java` | Event persistence and filtered paging |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/audit/AuditActor.java` | Explicit actor identifier and optional role |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/audit/AuditEventService.java` | Serialize safe metadata and persist events |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/audit/AuditEventFilter.java` | Typed time, actor, type, and outcome filters |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/AuditoriaController.java` | Protected paginated read endpoint |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/auditoria/AuditEventResponse.java` | Allowlisted response fields |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/auditoria/AuditEventPageResponse.java` | Page content and pagination metadata |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/security/SecurityConfig.java` | `ADMIN`/`AUDITOR` endpoint authorization |
| `02_BASE_DE_DATOS/01_SCHEMA_DDL_POSTGRESQL.sql` | Reference PostgreSQL schema, including the audit table and trigger |
| `02_BASE_DE_DATOS/README.md` | Explain additive migrations and audit-event limits |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/repository/UsuarioAppMigrationTest.java` | H2 migration and preservation regression |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/repository/AuditEventsPostgresMigrationTest.java` | PostgreSQL migration and trigger integration test |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/audit/AuditEventServiceTest.java` | Serialization, persistence, and privacy tests |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/web/controller/AuditoriaControllerTest.java` | Filters, response shape, paging, and access tests |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/AutenticacionServiceTest.java` | Login and password-change auditing |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/web/controller/AutenticacionControllerTest.java` | Session, client IP, generic failures, and logout behavior |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/UsuarioCuentaServiceTest.java` | User-created audit event and failure behavior |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/IncidenteServiceTest.java` | Manual/automatic incident and status events |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/EntidadFinancieraServiceTest.java` | Entity-created event and mutation rollback |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/AuditEventTransactionTest.java` | Verify a failed event write rolls back its business mutation |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/SftReportServiceTest.java` | SFT report event |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/security/SecurityConfigTest.java` | Role matrix for audit reads |
| `04_FRONTEND_UI/auditoria.html` | Real-event table, filters, status messages, and pagination controls |
| `04_FRONTEND_UI/js/auditoria.js` | Load, filter, render, paginate, and export current results |
| `04_FRONTEND_UI/js/app.js` | Remove duplicate legacy audit-page handlers and fake hash export behavior |
| `04_FRONTEND_UI/css/styles.css` | Small styles for loading/error/empty states and pagination if existing tokens do not cover them |

---

### Task 1: Add portable and PostgreSQL-specific migrations

**Files:**
- Modify: `03_BACKEND_SPRINGBOOT/pom.xml`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/resources/application.yml`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/resources/application-local.yml`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/resources/application.yml`
- Create: `03_BACKEND_SPRINGBOOT/src/main/resources/db/migration/V2__create_audit_events.sql`
- Create: `03_BACKEND_SPRINGBOOT/src/main/resources/db/vendor/postgresql/V3__audit_events_append_only.sql`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/repository/UsuarioAppMigrationTest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/repository/AuditEventsPostgresMigrationTest.java`
- Modify: `02_BASE_DE_DATOS/01_SCHEMA_DDL_POSTGRESQL.sql`
- Modify: `02_BASE_DE_DATOS/README.md`

**Interfaces:**
- PostgreSQL loads `classpath:db/migration` plus `classpath:db/vendor/postgresql`; H2 local/test profiles load only `classpath:db/migration`.
- H2 applies V1 and V2; PostgreSQL 15 applies V1, V2, and the PostgreSQL-only V3.

- [ ] **Step 1: Extend the H2 migration test before adding the migration**

Update the existing Flyway configuration to use only the common migration location and add an assertion that `audit_events` exists after migration. Keep the existing `incidentes` row preservation assertion unchanged:

```java
Flyway.configure()
        .dataSource(url, "sa", "")
        .locations("classpath:db/migration")
        .baselineOnMigrate(true)
        .baselineVersion("0")
        .load()
        .migrate();
```

Add a query against `INFORMATION_SCHEMA.TABLES` for `audit_events`. Run:

```bash
mvn -f 03_BACKEND_SPRINGBOOT/pom.xml -Dtest=UsuarioAppMigrationTest test
```

Expected: FAIL because V2 does not exist yet.

- [ ] **Step 2: Add a PostgreSQL integration test for trigger behavior**

Add test-scoped `org.testcontainers:junit-jupiter` and `org.testcontainers:postgresql` dependencies, using the Spring Boot dependency-management versions. Create a `PostgreSQLContainer<>("postgres:15-alpine")`, configure Flyway locations as `classpath:db/migration` and `classpath:db/vendor/postgresql`, insert one event, and assert each mutation fails:

```java
assertThatThrownBy(() -> jdbcTemplate.update(
        "UPDATE audit_events SET outcome = 'FAILURE' WHERE id = ?", eventId))
        .isInstanceOf(DataAccessException.class);
assertThatThrownBy(() -> jdbcTemplate.update(
        "DELETE FROM audit_events WHERE id = ?", eventId))
        .isInstanceOf(DataAccessException.class);
```

Run the new test by itself with Docker available:

```bash
mvn -f 03_BACKEND_SPRINGBOOT/pom.xml -Dapi.version=1.40 -Dtest=AuditEventsPostgresMigrationTest test
```

Expected: FAIL because the audit table and trigger are not present.

- [ ] **Step 3: Implement V2, V3, and vendor-aware Flyway configuration**

Use portable SQL for V2 with these columns: `id BIGSERIAL PRIMARY KEY`, `occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`, `event_type VARCHAR(40) NOT NULL`, `outcome VARCHAR(16) NOT NULL`, `actor_identifier VARCHAR(254) NOT NULL`, nullable `actor_role VARCHAR(40)`, `resource_type VARCHAR(80)`, `resource_id VARCHAR(120)`, `source_ip VARCHAR(45)`, and `details TEXT NOT NULL DEFAULT '{}'`. Add indexes for `occurred_at`, `actor_identifier`, and `event_type`.

In V3, create a PL/pgSQL trigger function that raises an exception and attach it `BEFORE UPDATE OR DELETE` on `audit_events`. Put it under `db/vendor/postgresql`, outside the recursively scanned common migration root. Configure the default PostgreSQL application with:

```yaml
spring:
  flyway:
    locations: classpath:db/migration,classpath:db/vendor/postgresql
```

Override `spring.flyway.locations` to `classpath:db/migration` in `application-local.yml` and test `application.yml`; remove the old H2 Flyway target cap. Mirror the PostgreSQL table, indexes, and trigger in `01_SCHEMA_DDL_POSTGRESQL.sql`. Extend the database README to state that the reference DDL is for initial setup and Flyway migrations are additive; do not run the DDL or migrations against a persistent database in this task.

- [ ] **Step 4: Run both migration tests**

Run:

```bash
mvn -f 03_BACKEND_SPRINGBOOT/pom.xml -Dapi.version=1.40 -Dtest=UsuarioAppMigrationTest,AuditEventsPostgresMigrationTest test
```

Expected: both tests pass, H2 preserves the pre-existing `incidentes` row, and PostgreSQL rejects both update and delete.

- [ ] **Step 5: Commit only the migration files**

```bash
git add 03_BACKEND_SPRINGBOOT/pom.xml 03_BACKEND_SPRINGBOOT/src/main/resources/application.yml 03_BACKEND_SPRINGBOOT/src/main/resources/application-local.yml 03_BACKEND_SPRINGBOOT/src/test/resources/application.yml 03_BACKEND_SPRINGBOOT/src/main/resources/db/migration/V2__create_audit_events.sql 03_BACKEND_SPRINGBOOT/src/main/resources/db/vendor/postgresql/V3__audit_events_append_only.sql 03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/repository/UsuarioAppMigrationTest.java 03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/repository/AuditEventsPostgresMigrationTest.java 02_BASE_DE_DATOS/01_SCHEMA_DDL_POSTGRESQL.sql 02_BASE_DE_DATOS/README.md
git commit -m "feat: add append-only audit event migrations"
```

Append the required `Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>` trailer to the commit message.

### Task 2: Add the audit event model and write service

**Files:**
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/entity/AuditEvent.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/enums/AuditEventType.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/enums/AuditEventOutcome.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/repository/AuditEventRepository.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/audit/AuditActor.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/audit/AuditEventService.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/audit/AuditEventServiceTest.java`

**Interfaces:**
- `AuditActor(String identifier, String role)` carries an email or system identifier and an optional role.
- `AuditEventService.registrar(AuditEventType type, AuditEventOutcome outcome, AuditActor actor, String resourceType, String resourceId, String sourceIp, Map<String, Object> details)` writes one event.
- `AuditEvent.details` stores JSON text; API serialization will expose parsed/allowlisted metadata only.
- Event writes use the caller's transaction (`REQUIRED`); the service must not create an independent transaction for business mutations.
- `AuditEventService.registrar` uses `AuditEventRepository.saveAndFlush(event)` so persistence failures surface before the caller returns.

- [ ] **Step 1: Write service tests for persisted fields and secret exclusion**

Mock `AuditEventRepository` and assert that `registrar` creates an entity with the supplied actor, event, outcome, resource, source IP, and JSON metadata. Add a test proving a repository exception propagates, one proving non-authentication events cannot carry a source IP, and one proving a forbidden `token` metadata key is rejected before repository persistence. Use only a dummy test value for that rejection case; other details fixtures should contain safe metadata such as `{"ticket":"INC-1"}`.

- [ ] **Step 2: Run the focused tests to confirm they fail**

```bash
mvn -f 03_BACKEND_SPRINGBOOT/pom.xml -Dtest=AuditEventServiceTest test
```

Expected: FAIL because the model, repository, service, and enums are not defined.

- [ ] **Step 3: Implement the entity, enums, repository, actor, and service**

Map `AuditEvent` to `audit_events`; use `Instant` for `occurred_at`, string enum persistence for `event_type` and `outcome`, and `String` for the `details` JSON text. Define exactly these event types:

```java
LOGIN_SUCCESS, LOGIN_FAILURE, LOGOUT, PASSWORD_CHANGED, USER_CREATED,
INCIDENT_CREATED, INCIDENT_AUTO_CREATED, INCIDENT_CATEGORY_CREATED,
INCIDENT_STATUS_CHANGED, ENTITY_CREATED, SFT_REPORT_GENERATED
```

Serialize `Map<String, Object>` with the configured `ObjectMapper`. Reject metadata keys named `password`, `passwordHash`, `token`, `authorization`, `secret`, or `body` case-insensitively, including nested objects. Convert serialization failures to an explicit unchecked audit-persistence exception; do not catch and ignore repository errors. Restrict `sourceIp` to the three authentication event types.

- [ ] **Step 4: Run audit service and migration tests**

```bash
mvn -f 03_BACKEND_SPRINGBOOT/pom.xml -Dapi.version=1.40 -Dtest=AuditEventServiceTest,UsuarioAppMigrationTest,AuditEventsPostgresMigrationTest test
```

Expected: all selected tests pass.

- [ ] **Step 5: Commit the audit model**

```bash
git add 03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/entity/AuditEvent.java 03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/enums/AuditEventType.java 03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/enums/AuditEventOutcome.java 03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/repository/AuditEventRepository.java 03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/audit/AuditActor.java 03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/audit/AuditEventService.java 03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/audit/AuditEventServiceTest.java
git commit -m "feat: add audit event persistence service"
```

Append the required Copilot co-author trailer.

### Task 3: Audit login, logout, password changes, and account creation

**Files:**
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/AutenticacionService.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/AutenticacionController.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/UsuarioCuentaService.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/UsuarioAdminController.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/AutenticacionServiceTest.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/web/controller/AutenticacionControllerTest.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/UsuarioCuentaServiceTest.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/security/SecurityConfigTest.java`

**Interfaces:**
- Change authentication to `autenticar(String email, String password, String sourceIp)`; the controller passes only `request.getRemoteAddr()`.
- Password change and user creation call `AuditEventService.registrar` inside their existing `@Transactional` methods.
- Login event persistence completes before `AutenticacionController` saves the `SecurityContext` to the HTTP session.

- [ ] **Step 1: Add failing service/controller tests**

Cover successful and failed login events, password changes, and account creation. Verify that login passes `HttpServletRequest.getRemoteAddr()` as the source IP. Add a controller test where audit persistence throws and assert the login response is a server error and no session is created. Add logout coverage where audit persistence throws but the session is still invalidated. Add a test that an audit `DataIntegrityViolationException` during user creation is not translated into `CorreoDuplicadoException`.

- [ ] **Step 2: Run the focused authentication tests**

```bash
mvn -f 03_BACKEND_SPRINGBOOT/pom.xml -Dtest=AutenticacionServiceTest,AutenticacionControllerTest,UsuarioCuentaServiceTest,SecurityConfigTest test
```

Expected: FAIL because the new audit calls and error cases are not implemented.

- [ ] **Step 3: Record authentication events before session establishment**

In `AutenticacionService.autenticar`, record `LOGIN_SUCCESS` after credentials and active-account checks succeed, or record `LOGIN_FAILURE` before rethrowing an `AuthenticationException`. Store only the normalized attempted email and client IP; never store the password. Keep the failure message generic. Because the controller only catches `AuthenticationException`, audit persistence failures must propagate as server errors instead of becoming `401`.

In `AutenticacionController`, pass `servletRequest.getRemoteAddr()` to `autenticar`. For logout, invalidate the security context and session first, then attempt `LOGOUT`; if the audit write fails, log the exception and return a server error without restoring the session. Record `PASSWORD_CHANGED` after the password update inside the existing transaction.

- [ ] **Step 4: Record user creation without masking audit failures**

In `UsuarioCuentaService.crearUsuario`, keep the duplicate-email `try/catch` limited to `repository.saveAndFlush(usuario)`. After that block, register `USER_CREATED` with the normalized email, role, and generated account ID in the same transaction. Do not include the temporary password or password hash in details or logs. Pass the authenticated creator's identifier and role from `UsuarioAdminController`.

- [ ] **Step 5: Run the focused tests and commit**

```bash
mvn -f 03_BACKEND_SPRINGBOOT/pom.xml -Dtest=AutenticacionServiceTest,AutenticacionControllerTest,UsuarioCuentaServiceTest,SecurityConfigTest test
```

Expected: all selected tests pass; failed logins remain generic, audit failures do not create sessions, logout always clears the session, and account audit failures are not mislabeled as duplicate email.

Commit only the listed auth/account files with message `feat: audit authentication and account events`, including the required Copilot co-author trailer.

### Task 4: Audit business mutations in the same transaction

**Files:**
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/IncidenteService.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/IncidenteController.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/EntidadFinancieraService.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/EntidadFinancieraController.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/SftReportService.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/ReporteBCRPController.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/IncidenteServiceTest.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/EntidadFinancieraServiceTest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/AuditEventTransactionTest.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/SftReportServiceTest.java`

**Interfaces:**
- Pass `AuditActor` explicitly from authenticated controllers to manual incident, entity-create, and SFT-report operations.
- Automatic incidents use `new AuditActor("SISTEMA_TELEMETRIA_DAEMON", "SYSTEM")`.
- Audit calls remain within the existing transactional service methods.

- [ ] **Step 1: Add failing event assertions**

Add service tests asserting `INCIDENT_CREATED`, `INCIDENT_AUTO_CREATED`, `INCIDENT_STATUS_CHANGED`, `ENTITY_CREATED`, and `SFT_REPORT_GENERATED`. Assert `INCIDENT_CATEGORY_CREATED` only when automatic incident creation actually inserts the category. Assert automatic events use the telemetry daemon actor.

- [ ] **Step 2: Run the affected service tests**

```bash
mvn -f 03_BACKEND_SPRINGBOOT/pom.xml -Dtest=IncidenteServiceTest,EntidadFinancieraServiceTest,SftReportServiceTest test
```

Expected: FAIL because the services do not yet persist audit events.

- [ ] **Step 3: Add the audit calls at mutation boundaries**

Record each event after the corresponding entity save succeeds and before the service transaction completes. For status changes, retain the existing `historial_estados` write and add the general `INCIDENT_STATUS_CHANGED` event. Use only identifiers and bounded metadata such as ticket, previous/new state, report ID, or entity code; never copy `trazaError`, full descriptions, or request bodies into `details`.

Change entity creation to accept an `AuditActor` from the controller. Pass the current actor through `ReporteBCRPController` to the existing `SftReportService` generation method. The automatic telemetry path must keep working without an HTTP request.

- [ ] **Step 4: Verify rollback when event persistence fails**

Add one Spring integration test for entity creation using the H2 test profile and a mocked `AuditEventRepository` that throws from `saveAndFlush`. Invoke the proxied `EntidadFinancieraService.guardar(...)`, then query in a fresh transaction and assert the entity was not committed. Keep Mockito unit tests for event choice and actor values.

Run:

```bash
mvn -f 03_BACKEND_SPRINGBOOT/pom.xml -Dtest=IncidenteServiceTest,EntidadFinancieraServiceTest,SftReportServiceTest,AuditEventTransactionTest test
```

Expected: all selected tests pass and the failed audit write leaves no created entity.

- [ ] **Step 5: Commit the business-event instrumentation**

Commit only the listed business services, controllers, and tests with message `feat: audit SIGIR business mutations`, including the required Copilot co-author trailer.

### Task 5: Expose a protected, filtered audit query

**Files:**
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/audit/AuditEventFilter.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/repository/AuditEventRepository.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/audit/AuditEventService.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/AuditoriaController.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/auditoria/AuditEventResponse.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/auditoria/AuditEventPageResponse.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/security/SecurityConfig.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/web/controller/AuditoriaControllerTest.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/security/SecurityConfigTest.java`

**Interfaces:**
- `GET /api/v1/auditoria` accepts `page`, `size`, `desde`, `hasta`, `actor`, `tipo`, and `resultado`.
- `AuditEventFilter(Instant desde, Instant hasta, String actor, AuditEventType tipo, AuditEventOutcome resultado)` is passed to the service.
- The response page contains `content`, `page`, `size`, `totalElements`, and `totalPages`; each event exposes only `id`, `occurredAt`, `eventType`, `outcome`, actor fields, resource fields, `sourceIp`, and safe `details`.

- [ ] **Step 1: Write endpoint and repository tests**

Test default page size 50, maximum size 100, descending `occurredAt`, each filter, invalid date ranges, response fields, and authorization for ADMIN/AUDITOR versus SUPERVISOR/OPERADOR. Assert the response contains no password, password hash, or session token fields.

- [ ] **Step 2: Run the focused endpoint tests**

```bash
mvn -f 03_BACKEND_SPRINGBOOT/pom.xml -Dtest=AuditoriaControllerTest,SecurityConfigTest test
```

Expected: FAIL because the route and DTOs do not exist.

- [ ] **Step 3: Implement filtered paging and strict access**

Use `JpaSpecificationExecutor<AuditEvent>` to compose optional filters. Enforce page size 50 when omitted and reject values outside 1–100 with a `400`; do not accept caller sort parameters as a way to change the required newest-first order. Validate `desde <= hasta`. Add the `/api/v1/auditoria` matcher for `ADMIN` and `AUDITOR` before the existing catch-all `/api/v1/**` deny rule.

Map entities to `AuditEventResponse` explicitly; do not serialize the JPA entity directly. Parse `details` JSON into an allowlisted metadata map and return no request bodies or authentication secrets.

- [ ] **Step 4: Run endpoint, migration, and service test groups**

```bash
mvn -f 03_BACKEND_SPRINGBOOT/pom.xml -Dapi.version=1.40 -Dtest=AuditoriaControllerTest,SecurityConfigTest,AuditEventServiceTest,UsuarioAppMigrationTest,AuditEventsPostgresMigrationTest test
```

Expected: all selected tests pass.

- [ ] **Step 5: Commit the read API**

Commit only the audit query, DTO, security, and test files with message `feat: expose paginated audit events`, including the required Copilot co-author trailer.

### Task 6: Replace audit-page samples with live API results

**Files:**
- Modify: `04_FRONTEND_UI/auditoria.html`
- Create: `04_FRONTEND_UI/js/auditoria.js`
- Modify: `04_FRONTEND_UI/js/app.js`
- Modify: `04_FRONTEND_UI/css/styles.css` only if existing styles cannot represent the required states.

**Interfaces:**
- The page calls `ApiClient.request('/auditoria?...')`, preserving same-origin credentials and CSRF conventions.
- The UI sends only server-supported filters and consumes the page response defined in Task 5.

- [ ] **Step 1: Remove sample rows, demo modals, and unsupported integrity claims**

Replace the seven hard-coded sample rows with an empty `<tbody id="tableBodyAudit">`, remove sample counts, demo modal markup, and invented hash/verification columns, and provide columns for time, event, outcome, actor, resource, and authentication IP. Replace fictional filter options with event type, outcome, actor search, and `datetime-local` range controls. Keep the default page size at 50.

- [ ] **Step 2: Add the page-specific JavaScript and remove duplicate handlers**

Create `js/auditoria.js` to fetch the page, render values with `textContent` or escaped text, reload on filter changes, update next/previous controls, and show distinct loading, empty, and error states. Use this query construction:

```javascript
const params = new URLSearchParams({ page: String(page), size: '50' });
if (actor) params.set('actor', actor);
if (eventType) params.set('tipo', eventType);
if (outcome) params.set('resultado', outcome);
if (desde) params.set('desde', new Date(desde).toISOString());
if (hasta) params.set('hasta', new Date(hasta).toISOString());
const response = await ApiClient.request(`/auditoria?${params}`);
```

Remove the page's inline sample modal/filter/export functions and the duplicate audit-page event listeners in `app.js`; keep unrelated dashboard behavior unchanged. Retain CSV export only for the current API page and label it accordingly, with no generated integrity/signature claim. Convert `datetime-local` filter values to ISO timestamps as shown. Load `js/auditoria.js` after `js/api-client.js`.

- [ ] **Step 3: Validate JavaScript syntax and page structure**

Run:

```bash
node --check 04_FRONTEND_UI/js/auditoria.js
```

Expected: exit code 0. Open the page in the existing local app and verify: real rows render; filters and pagination reload the API; an empty response says there are no events; a failed request shows an error rather than sample data; long actor/resource values do not inject HTML.

- [ ] **Step 4: Commit the live audit page**

Commit only the audit page, its page-specific JavaScript, and directly related styles/app handler changes with message `feat: display persisted audit events`, including the required Copilot co-author trailer.

### Task 7: Run integrated verification and review documentation

**Files:**
- Review all files from Tasks 1–6.
- Modify `02_BASE_DE_DATOS/README.md` or the project README only if the implementation changed the documented migration or endpoint behavior.

- [ ] **Step 1: Run the backend test suite**

```bash
mvn -f 03_BACKEND_SPRINGBOOT/pom.xml -Dapi.version=1.40 test
```

Expected: all existing and new tests pass. The PostgreSQL trigger test must execute against its isolated PostgreSQL 15 Testcontainer; do not report a skipped test as trigger validation.

- [ ] **Step 2: Inspect migration and API changes**

```bash
git diff --check
git diff -- 03_BACKEND_SPRINGBOOT/src/main/resources/db/migration 03_BACKEND_SPRINGBOOT/src/main/resources/application.yml 02_BASE_DE_DATOS/01_SCHEMA_DDL_POSTGRESQL.sql
```

Confirm V2 is additive and portable, V3 is vendor-scoped, no persistent database was migrated, and the reference DDL matches the migrations.

- [ ] **Step 3: Verify the authenticated browser flow**

Run the application against its isolated local H2 profile or a disposable PostgreSQL instance; sign in as an ADMIN and AUDITOR, create one account, create an entity, create an incident and advance it through `EN_EVALUACION`, `EN_MITIGACION`, `RESUELTO`, and `CERRADO`, then generate an SFT report. Confirm each operation appears in the audit page with the expected actor and event type. Confirm a SUPERVISOR/OPERADOR cannot read `/api/v1/auditoria`, failed logins have no session, logout invalidates the session, and the page never falls back to sample events.

- [ ] **Step 4: Report validation without deploying**

Record the Maven result, whether the PostgreSQL integration test executed, the browser checks completed, and any environment limitation. Do not run deployment or migration against the persistent SIGIR database in this task.
