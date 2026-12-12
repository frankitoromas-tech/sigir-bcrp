# Public User Registration Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add public account requests to SIGIR, with no access until an ADMIN approves and assigns a role.

**Architecture:** Store pending requests in a separate `solicitudes_usuarios` table so they are not loadable by Spring Security. A public CSRF-protected endpoint records requests; ADMIN resolves them from `Usuarios`, and all decisions share a transaction with their audit event. Nginx rate-limits registration and Docker Compose keeps the backend host port on loopback.

**Tech Stack:** Java 17, Spring Boot 3.3, Spring Security, JPA, Flyway, PostgreSQL, H2, vanilla HTML/CSS/JavaScript, Nginx, Docker Compose.

**Spec:** `docs/superpowers/specs/2026-12-11-public-user-registration-design.md`

## Global Constraints

- Accept any valid email, without email verification or email notifications.
- Keep requests pending until an ADMIN approves; never allow a requester to select a role.
- ADMIN selects one of the existing roles when approving.
- Hash passwords with BCrypt; never include cleartext passwords or hashes in responses, audit details, or application logs.
- Return `202 Accepted` with the same body for new, duplicate-account, and duplicate-pending requests.
- Keep CSRF enabled and restrict pending-request administration to ADMIN.
- Rate-limit registration to 5 requests per minute per IP, with a burst of 3, and return `429`.
- Publish the backend host port only on `127.0.0.1`; route public traffic through Nginx.
- Add a portable Flyway migration at V4; do not migrate the persistent database or deploy.
- Do not create commits; the user will commit the finished local changes.

---

## File Map

| File | Responsibility |
| --- | --- |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/entity/SolicitudUsuario.java` | Persist one pending signup request and its BCrypt hash |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/repository/SolicitudUsuarioRepository.java` | Find pending requests, enforce uniqueness, and lock rows during resolution |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/SolicitudUsuarioService.java` | Create requests, list pending requests, approve, reject, and audit decisions |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/RegistroPublicoController.java` | Expose the public request endpoint |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/SolicitudUsuarioAdminController.java` | Expose ADMIN-only list, approve, and reject endpoints |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/usuarios/` | Validate public signup and expose safe pending-request data |
| `03_BACKEND_SPRINGBOOT/src/main/resources/db/migration/V4__create_user_registration_requests.sql` | Create the portable pending-request table |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/enums/AuditEventType.java` | Add request, approval, and rejection events |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/audit/AuditEventService.java` | Permit source IP for public registration events |
| `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/security/SecurityConfig.java` | Permit the exact public request route while retaining CSRF and ADMIN guards |
| `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/` | Verify migration, registration, approval, rejection, audit, and access control |
| `04_FRONTEND_UI/login.html` | Add a visible request-account action and registration view |
| `04_FRONTEND_UI/js/registro-usuario.js` | Switch login/registration views and submit signup requests |
| `04_FRONTEND_UI/usuarios.html` | Add the pending-request panel and resolution controls |
| `04_FRONTEND_UI/js/usuarios.js` | Load, approve, reject, and refresh pending requests |
| `04_FRONTEND_UI/css/styles.css` | Style pending requests with the existing SIGIR system |
| `05_DESPLIEGUE_Y_SCRIPTS/nginx.conf` | Apply an exact-path IP rate limit and return HTTP 429 |
| `05_DESPLIEGUE_Y_SCRIPTS/docker-compose.yml` | Keep backend host access on loopback |
| `02_BASE_DE_DATOS/01_SCHEMA_DDL_POSTGRESQL.sql` | Keep the reference PostgreSQL schema aligned |
| `02_BASE_DE_DATOS/README.md` and `02_BASE_DE_DATOS/DICCIONARIO_DE_DATOS.md` | Document the new table and registration lifecycle |

## Task 1: Create Pending-Request Persistence

**Files:**
- Create: `03_BACKEND_SPRINGBOOT/src/main/resources/db/migration/V4__create_user_registration_requests.sql`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/entity/SolicitudUsuario.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/repository/SolicitudUsuarioRepository.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/repository/SolicitudUsuarioMigrationTest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/repository/SolicitudUsuarioRepositoryTest.java`

**Interfaces:**
- Produces `SolicitudUsuario(String email, String nombre, String passwordHash)` with normalized email and generated `solicitadoEn`.
- Produces `SolicitudUsuarioRepository.existsByEmail(String email)`, `findAllByOrderBySolicitadoEnAsc()`, and `Optional<SolicitudUsuario> findByIdForUpdate(Long id)`.

- [ ] **Step 1: Write the failing migration test.** Create an isolated H2 database, run Flyway with `classpath:db/migration`, then assert that `solicitudes_usuarios` exists, has a unique email constraint, and leaves an existing `incidentes` row intact.

```java
@Test
void createsPendingRequestsWithoutChangingExistingBusinessData() throws Exception {
    String databaseName = "solicitud_migration_" + UUID.randomUUID().toString().replace("-", "");
    String url = "jdbc:h2:mem:" + databaseName + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
    DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
    try (var connection = dataSource.getConnection();
         var statement = connection.createStatement()) {
        statement.execute("CREATE TABLE incidentes (id BIGINT PRIMARY KEY, marcador VARCHAR(40))");
        statement.execute("INSERT INTO incidentes VALUES (1, 'preserved')");
    }

    Flyway.configure()
            .dataSource(url, "sa", "")
            .locations("classpath:db/migration")
            .baselineOnMigrate(true)
            .baselineVersion("0")
            .load()
            .migrate();

    try (var connection = dataSource.getConnection();
         var statement = connection.createStatement();
         var rows = statement.executeQuery("SELECT marcador FROM incidentes WHERE id = 1")) {
        assertThat(rows.next()).isTrue();
        assertThat(rows.getString(1)).isEqualTo("preserved");
    }

    try (var connection = dataSource.getConnection();
         var statement = connection.createStatement();
         var tables = statement.executeQuery(
                 "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES "
                         + "WHERE LOWER(TABLE_NAME) = 'solicitudes_usuarios'")) {
        assertThat(tables.next()).isTrue();
        assertThat(tables.getInt(1)).isEqualTo(1);
        statement.execute("INSERT INTO solicitudes_usuarios (email, nombre, password_hash) "
                + "VALUES ('user@example.com', 'User', 'hash')");
        assertThatThrownBy(() -> statement.execute(
                "INSERT INTO solicitudes_usuarios (email, nombre, password_hash) "
                        + "VALUES ('user@example.com', 'Duplicate', 'hash')"))
                .isInstanceOf(SQLException.class);
    }
}
```

- [ ] **Step 2: Run the migration test and confirm it fails because V4 is absent.**

Run from `03_BACKEND_SPRINGBOOT`:

```bash
mvn -q -Dtest=SolicitudUsuarioMigrationTest test
```

Expected: FAIL because the migration does not create `solicitudes_usuarios`.

- [ ] **Step 3: Add the portable migration, entity, and repository.** Use an identity primary key, normalized unique email, `nombre`, `password_hash`, and `solicitado_en`. Use `TIMESTAMP WITH TIME ZONE`, which is supported by the existing H2 PostgreSQL-mode migration tests and PostgreSQL.

```sql
CREATE TABLE solicitudes_usuarios (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    nombre VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    solicitado_en TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_solicitudes_usuarios_email UNIQUE (email),
    CONSTRAINT chk_solicitudes_usuarios_email_normalizado
        CHECK (email = LOWER(BTRIM(email)))
);
```

Use `@Lock(LockModeType.PESSIMISTIC_WRITE)` on a dedicated `findByIdForUpdate(Long id)` repository query. Keep the pending entity out of `UsuarioAppDetailsService`.

- [ ] **Step 4: Add repository tests for normalized email and uniqueness.** Reuse the H2 `@DataJpaTest` conventions from `UsuarioAppRepositoryTest`.
- [ ] **Step 5: Run migration and repository tests.**

```bash
mvn -q -Dtest=SolicitudUsuarioMigrationTest,UsuarioAppMigrationTest,SolicitudUsuarioRepositoryTest test
```

Expected: PASS. The migration test must still read the preserved `incidentes` row.

## Task 2: Add Public Registration and Audit

**Files:**
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/usuarios/RegistrarSolicitudUsuarioRequest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/usuarios/SolicitudUsuarioRecibidaResponse.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/SolicitudUsuarioService.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/RegistroPublicoController.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/enums/AuditEventType.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/audit/AuditEventService.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/security/SecurityConfig.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/SolicitudUsuarioServiceTest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/web/controller/RegistroPublicoControllerTest.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/security/SecurityConfigTest.java`

**Interfaces:**
- `RegistrarSolicitudUsuarioRequest(String email, String nombre, String password)` validates email, name, and a 12-character minimum password.
- `SolicitudUsuarioService.solicitar(RegistrarSolicitudUsuarioRequest request, String sourceIp)` records a pending request or a duplicate-attempt audit event.
- `SolicitudUsuarioService.registrarDuplicadoTrasConflicto(...)` writes the duplicate audit in a new transaction after a unique-key race rolls back the insert.
- `RegistroPublicoController.registrar(...)` returns `202 Accepted` with the same `SolicitudUsuarioRecibidaResponse` for new and duplicate requests.

- [ ] **Step 1: Write service tests for the accepted request path.** Assert email normalization, BCrypt encoding, a pending row, and `USER_REGISTRATION_REQUESTED` success. Assert that the raw password is absent from the saved entity hash, audit metadata, and response.
- [ ] **Step 2: Add failing duplicate and validation tests.** Existing account and existing pending request both return the generic accepted response; neither creates another request. Invalid email, blank name, and short passwords return validation errors without persistence.
- [ ] **Step 3: Implement the request service transaction.** Check both `UsuarioAppRepository.existsByEmail` and `SolicitudUsuarioRepository.existsByEmail`. For a duplicate found by either check, persist a failure audit event without inserting a request. For a new request, persist its BCrypt hash and success audit event in one transaction. If a unique-constraint race occurs, throw a typed duplicate exception so the request transaction rolls back; the controller catches it after rollback and calls `registrarDuplicadoTrasConflicto(...)`, annotated with `REQUIRES_NEW`, before returning the same generic response.
- [ ] **Step 4: Add the public controller and DTOs.** Accept only email, name, and password. Read the source IP from `HttpServletRequest.getRemoteAddr()`. Do not read untrusted forwarding headers. Keep the duplicate and new-request response body identical.
- [ ] **Step 5: Extend audit and security policy.** Add `USER_REGISTRATION_REQUESTED`; allow its event to include source IP and expose only approved metadata. Permit only `POST /api/v1/auth/registration-requests`; leave CSRF enabled and keep the remaining `/api/v1/auth/**` routes authenticated.
- [ ] **Step 6: Verify the public endpoint and security boundary.**

```bash
mvn -q -Dtest=SolicitudUsuarioServiceTest,RegistroPublicoControllerTest,SecurityConfigTest test
```

Expected: PASS for CSRF-protected anonymous registration; FAIL without CSRF; no endpoint exposes whether the email already exists.

## Task 3: Add ADMIN Approval and Rejection

**Files:**
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/usuarios/SolicitudUsuarioPendienteResponse.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/usuarios/AprobarSolicitudUsuarioRequest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/SolicitudUsuarioAdminController.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/SolicitudUsuarioService.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/enums/AuditEventType.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/security/SecurityConfigTest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/web/controller/SolicitudUsuarioAdminControllerTest.java`

**Interfaces:**
- `SolicitudUsuarioService.listarPendientes()` returns only safe DTO fields: ID, email, name, request time.
- `SolicitudUsuarioService.aprobar(Long id, RolUsuario rol, String actorEmail, String actorRole)` creates the active account and removes the pending row atomically.
- `SolicitudUsuarioService.rechazar(Long id, String actorEmail, String actorRole)` removes the request atomically.

- [ ] **Step 1: Write failing tests for listing and role approval.** Verify that a request is returned without its hash; approving with each supported role creates one active `UsuarioApp` with the submitted password hash, `debeCambiarPassword=false`, and `creadoPor` set to the approving ADMIN.
- [ ] **Step 2: Write failing rejection and conflict tests.** Rejection creates no account and removes the pending hash. Approval returns conflict if an account with that email appeared after the request. A second resolution attempt cannot create a duplicate account.
- [ ] **Step 3: Implement transactional resolution.** Lock the request with `findByIdForUpdate`; recheck account-email uniqueness; on approval persist the user, delete the request, and write `USER_REGISTRATION_APPROVED` in the same transaction. On rejection delete the request and write `USER_REGISTRATION_REJECTED` in the same transaction.
- [ ] **Step 4: Add ADMIN controller routes.** Implement the three routes from the spec. Derive actor email and role from the authenticated principal. Return `409` for a request whose email is already in use, `404` for a missing pending request, and never return a hash.
- [ ] **Step 5: Verify ADMIN-only access and audit rollback.** Add MockMvc cases for unauthenticated callers and `SUPERVISOR`, `OPERADOR`, and `AUDITOR`; all must receive `403` for pending-request administration. Mock an audit failure and assert that neither account creation nor request deletion commits.
- [ ] **Step 6: Run backend service, controller, and security tests.**

```bash
mvn -q -Dtest=SolicitudUsuarioServiceTest,SolicitudUsuarioAdminControllerTest,SecurityConfigTest test
```

Expected: PASS. Login must continue to reject pending requests because they are not present in `usuarios_app`.

## Task 4: Add Registration and Approval UI

**Files:**
- Modify: `04_FRONTEND_UI/login.html`
- Create: `04_FRONTEND_UI/js/registro-usuario.js`
- Modify: `04_FRONTEND_UI/usuarios.html`
- Modify: `04_FRONTEND_UI/js/usuarios.js`
- Modify: `04_FRONTEND_UI/css/styles.css`

**Interfaces:**
- Login form and registration form are mutually exclusive views in the existing login card.
- `registro-usuario.js` submits `POST /auth/registration-requests` using `ApiClient.request`.
- `usuarios.js` consumes the pending-request list and the approve/reject endpoints from Task 3.

- [ ] **Step 1: Add accessible registration markup and the secondary action.** Add a `Solicitar cuenta` control, a form with name, email, password, and confirmation, an error summary, a status region, and a `Volver al inicio de sesión` control. Do not add a role selector.
- [ ] **Step 2: Add view styles that reuse the existing login palette and typography.** Provide visible focus states, preserve the current card width, and verify long email/error text wraps at 375px.
- [ ] **Step 3: Implement form switching and validation.** Keep both controls keyboard-operable, focus the first field when opening the form, restore focus when returning, compare password confirmation, and require at least 12 characters.
- [ ] **Step 4: Submit through `ApiClient`.** Disable duplicate submits while pending; show the same confirmation for duplicate and new emails; display `429` without claiming a request was stored; show connection errors explicitly.
- [ ] **Step 5: Add the ADMIN pending-request panel.** Render name, email, and date with safe `textContent`. Each pending row has a role selector, `Aprobar`, and `Rechazar`; the approval request submits the selected role. After success, remove the row and refresh the pending count. Include loading, empty, error, and retry states.
- [ ] **Step 6: Verify the end-to-end browser flow on H2.** From `03_BACKEND_SPRINGBOOT`, run Spring Boot with the `local` profile, `SPRING_WEB_RESOURCES_STATIC_LOCATIONS=file:../04_FRONTEND_UI/`, a throwaway bootstrap ADMIN supplied only through environment variables, and `SIGIR_SESSION_COOKIE_SECURE=false`. Test form open/close, required fields, password confirmation, pending status, ADMIN approval/rejection, and 375px reflow. Confirm pending accounts cannot log in, the login form still works, and no new console errors appear.

## Task 5: Protect Ingress and Align Documentation

**Files:**
- Modify: `05_DESPLIEGUE_Y_SCRIPTS/nginx.conf`
- Modify: `05_DESPLIEGUE_Y_SCRIPTS/docker-compose.yml`
- Modify: `02_BASE_DE_DATOS/01_SCHEMA_DDL_POSTGRESQL.sql`
- Modify: `02_BASE_DE_DATOS/README.md`
- Modify: `02_BASE_DE_DATOS/DICCIONARIO_DE_DATOS.md`
- Modify: `04_FRONTEND_UI/README.md`
- Modify: `docs/superpowers/specs/2026-12-11-database-backed-user-auth-design.md`

- [ ] **Step 1: Add the Nginx request limit.** Define a `limit_req_zone` keyed by `$binary_remote_addr` at 5 requests per minute, add an exact registration-route location with burst 3 and `nodelay`, set `limit_req_status 429`, and preserve the existing proxy headers.
- [ ] **Step 2: Restrict the backend host binding.** Change the Compose mapping to `127.0.0.1:${BACKEND_PORT:-8080}:8080`. Confirm the frontend still reaches `sigir-backend:8080` over the internal Docker network.
- [ ] **Step 3: Align the SQL reference and documentation.** Add `solicitudes_usuarios` with the same columns and constraints as V4. Document the pending approval workflow, generic public response, lack of email verification, and the requirement to keep the backend private.
- [ ] **Step 4: Update the prior authentication spec.** Replace its obsolete public-registration exclusion with a link to the new design. Preserve its other approved authentication decisions.
- [ ] **Step 5: Validate configuration without deploying.** Run `nginx -t` against the project config using an installed Nginx binary or a temporary disposable Nginx container. Run `docker compose config` with a throwaway validation-only `POSTGRES_PASSWORD`; do not start the full Compose stack or connect to persistent data.
- [ ] **Step 6: Run the full backend suite and migration tests.**

```bash
mvn -q test
```

Expected: PASS, including H2 migration tests and PostgreSQL Testcontainers where Docker is available. If Docker is unavailable, report the skipped Testcontainers coverage explicitly.
- [ ] **Step 7: Check the final diff.** Run `git diff --check`, review only files touched by this plan, and confirm there are no secrets, public role selectors, account-enumeration responses, or changes to the persistent database.

## Execution Notes

- The working tree already contains unrelated uncommitted authentication and audit changes. Inspect and preserve them; do not reset, stage, or commit them.
- Use the H2 `local` profile for browser testing. Do not point the app at the persistent PostgreSQL volume.
- The user will create the commit after reviewing the completed local changes.
