# SIGIR-BCRP Database-Backed User Authentication Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace demo-only login with persistent PostgreSQL accounts and an intuitive, admin-only user creation flow.

**Architecture:** Spring Security authenticates normalized user records with BCrypt and maintains a CSRF-protected server session. Nginx serves the same-origin frontend and proxies the API; the admin UI creates persistent users through ADMIN-protected endpoints and reveals a generated temporary password once.

**Tech Stack:** Java 17, Spring Boot 3.3.3, Spring Security, Spring Data JPA, PostgreSQL 15, Flyway, static HTML/CSS/JavaScript, Docker Compose, JUnit 5, Mockito, MockMvc, H2.

**Spec:** `docs/superpowers/specs/2026-12-11-database-backed-user-auth-design.md`

## Global Constraints

- Java 17 and Spring Boot 3.3.3.
- Supported roles are exactly `ADMIN`, `SUPERVISOR`, `OPERADOR`, and `AUDITOR`.
- Only an authenticated `ADMIN` can list or create accounts.
- Store passwords only as BCrypt hashes; minimum user-chosen password length is 12 characters.
- Generate temporary passwords with a cryptographically secure random generator, show them once, and require a change on first sign-in.
- Bootstrap the first admin only from `SIGIR_BOOTSTRAP_ADMIN_EMAIL` and `SIGIR_BOOTSTRAP_ADMIN_PASSWORD`; no source-controlled/default production credentials.
- Use same-origin server sessions with `HttpOnly`, `SameSite=Strict` cookies and CSRF protection; never treat `sessionStorage` roles as authority.
- Do not retain the hard-coded demo credentials or random OTP as login/MFA.
- Preserve existing business tables and the active PostgreSQL volume; create and verify a backup before applying the migration locally.
- Limit the UX changes to login, forced password change, and account administration; leave other NOC screens unchanged.

---

## File Map

| Area | Files | Responsibility |
| --- | --- | --- |
| Account domain | `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/entity/UsuarioApp.java`, `.../domain/enums/RolUsuario.java`, `.../repository/UsuarioAppRepository.java` | Persist normalized account identity, BCrypt hash, role, active/first-login flags, timestamps, and creator |
| Database | `03_BACKEND_SPRINGBOOT/src/main/resources/db/migration/V1__create_usuarios_app.sql`, `03_BACKEND_SPRINGBOOT/pom.xml`, `.../src/main/resources/application.yml` | Versioned additive schema migration and Flyway configuration |
| Authentication | `.../security/UsuarioAppDetailsService.java`, `.../security/SecurityConfig.java`, `.../service/AutenticacionService.java`, `.../web/controller/AutenticacionController.java`, `.../web/dto/auth/*` | Session login/logout/profile, CSRF, password update, account status |
| Account management | `.../service/UsuarioCuentaService.java`, `.../web/controller/UsuarioAdminController.java`, `.../web/dto/usuarios/*` | ADMIN-only listing and account creation with one-time temporary password |
| Bootstrap | `.../security/UsuarioBootstrapRunner.java`, `.../src/test/resources/application.yml` | Idempotent first-admin creation from environment; test-only bootstrap values |
| Frontend shared auth | `04_FRONTEND_UI/js/api-client.js`, `04_FRONTEND_UI/js/auth-rbac.js`, `04_FRONTEND_UI/login.html`, `04_FRONTEND_UI/js/app.js`, `04_FRONTEND_UI/js/reportes.js` | CSRF/session-aware API calls, login without client-side credentials, and removal of Basic-auth request headers |
| Password onboarding | `04_FRONTEND_UI/cambiar-password.html`, `04_FRONTEND_UI/js/cambiar-password.js` | Required first-login password change |
| Admin UX | `04_FRONTEND_UI/usuarios.html`, `04_FRONTEND_UI/js/usuarios.js`, shared user-menu markup in `index.html`, `infraestructura.html`, `auditoria.html`, `reportes.html` | Account list, role/state labels, create flow, one-time password presentation |
| Deployment/docs | `05_DESPLIEGUE_Y_SCRIPTS/docker-compose.yml`, `.env.example`, deployment README, `02_BASE_DE_DATOS/README.md`, root `README.md`, `01_DOCUMENTACION_TECNICA/EVIDENCIAS_PROYECTO_FINAL.md`, `01_DOCUMENTACION_TECNICA/PLAN_MONITOREO_Y_OBSERVABILIDAD.md`, `01_DOCUMENTACION_TECNICA/PLAN_MANTENIMIENTO_Y_BACKUPS.md` | Bootstrap environment, local startup, migration/backup instructions, and evidence aligned to the course rubric |

## API Contract

- `GET /api/v1/auth/csrf` returns `{"token":"...","headerName":"X-CSRF-TOKEN"}` and establishes the anonymous session/token needed before login.
- `POST /api/v1/auth/login` accepts `{"email":"...","password":"..."}` and returns `200` with the safe identity DTO; invalid credentials return the same generic `401` response.
- `GET /api/v1/auth/me` returns `{"id":1,"email":"...","nombre":"...","rol":"OPERADOR","debeCambiarPassword":false}`.
- `POST /api/v1/auth/logout` invalidates the server session and CSRF state.
- `POST /api/v1/auth/password` accepts `{"currentPassword":"...","newPassword":"..."}` and clears the forced-change flag only after BCrypt verification and successful persistence.
- `GET /api/v1/admin/users` returns account DTOs without password hashes or temporary passwords.
- `POST /api/v1/admin/users` accepts `{"email":"...","nombre":"...","rol":"OPERADOR"}` and returns the created safe DTO plus `passwordTemporal` exactly once.
- All state-changing requests require the current CSRF header. The API contract is same-origin through Nginx.

## Role Matrix

| Role | API permissions |
| --- | --- |
| `ADMIN` | All existing operations and reads; list/create accounts |
| `SUPERVISOR` | Full incident/entity/report operations; no account administration |
| `OPERADOR` | Read entities/incidents/reports; create and mitigate incidents; cannot close incidents or administer accounts |
| `AUDITOR` | Read entities/incidents/history and generate/export reports; cannot mutate incidents or administer accounts |

Enforce these permissions in Spring Security/service authorization, not only in JavaScript. For `OPERADOR`, the state-transition service must reject `CERRADO` even though other allowed transitions work.

### Task 1: Account Entity and Additive Migration

**Files:**
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/enums/RolUsuario.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/domain/entity/UsuarioApp.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/repository/UsuarioAppRepository.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/resources/db/migration/V1__create_usuarios_app.sql`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/repository/UsuarioAppRepositoryTest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/repository/UsuarioAppMigrationTest.java`
- Modify: `03_BACKEND_SPRINGBOOT/pom.xml`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/resources/application.yml`

**Interfaces:**
- `RolUsuario`: enum constants `ADMIN`, `SUPERVISOR`, `OPERADOR`, `AUDITOR`.
- `UsuarioApp`: JPA entity `usuarios_app` with `Long id`, normalized unique `String email`, `String nombre`, `String passwordHash`, `RolUsuario rol`, `boolean activo`, `boolean debeCambiarPassword`, `Instant creadoEn`, nullable `String creadoPor`.
- `UsuarioAppRepository`: `Optional<UsuarioApp> findByEmail(String email)` and `boolean existsByEmail(String email)`.

- [ ] **Step 1: Write persistence and migration tests.** Test lowercase/trimmed email uniqueness at the service boundary, role persistence, active/forced-change defaults, and that running Flyway on an empty H2 PostgreSQL-mode database creates `usuarios_app` without requiring or dropping business tables.
- [ ] **Step 2: Run the focused tests and verify failure.** Run `mvn -B -f 03_BACKEND_SPRINGBOOT/pom.xml -Dtest=UsuarioAppRepositoryTest,UsuarioAppMigrationTest test`; the new types/migration must be missing or fail assertions.
- [ ] **Step 3: Add the minimal entity and migration.** Create only `usuarios_app`, with an identity primary key, unique normalized email, `CHECK` for the four role values, non-null BCrypt hash, `activo`, `debe_cambiar_password`, `creado_en`, and nullable creator email. Do not edit the existing destructive bootstrap DDL that begins by dropping business tables.
- [ ] **Step 4: Add Flyway dependencies/configuration and repository.** Add `flyway-core` and `flyway-database-postgresql`; configure baseline-on-migrate at version `0` so a pre-existing non-empty database without Flyway history can apply V1, while an empty database runs V1 normally. Keep the existing Hibernate behavior for legacy entities until a complete schema validation migration exists.
- [ ] **Step 5: Re-run the focused tests and commit.** Confirm the H2 migration test sees `usuarios_app` and the repository test persists/reloads all account fields; commit the domain and migration deliverable.

### Task 2: Bootstrap and Database Authentication

**Files:**
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/security/UsuarioAppDetailsService.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/security/UsuarioBootstrapRunner.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/AutenticacionService.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/security/UsuarioBootstrapRunnerTest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/security/UsuarioAppDetailsServiceTest.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/resources/application.yml`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/security/SecurityConfig.java`

**Interfaces:**
- `UsuarioAppDetailsService implements UserDetailsService`; `loadUserByUsername(String email)` normalizes the email, rejects missing/disabled accounts with `UsernameNotFoundException`, and maps `rol` to one `ROLE_*` authority.
- `AutenticacionService`: `UsuarioApp autenticar(String email, String password)` and `void cambiarPassword(UsuarioApp usuario, String currentPassword, String newPassword)`.
- Bootstrap runner reads `${SIGIR_BOOTSTRAP_ADMIN_EMAIL:}` and `${SIGIR_BOOTSTRAP_ADMIN_PASSWORD:}`. It creates one ADMIN only when the account table is empty, does nothing to an existing account, and fails startup with a clear configuration error if an empty database has no bootstrap values.

- [ ] **Step 1: Add failing service/bootstrap tests.** Cover normalized email login, password encoder matching, disabled account rejection, no duplicate bootstrap on restart, and explicit failure when an empty store has no bootstrap values.
- [ ] **Step 2: Implement the database-backed details service and bootstrap runner.** Encode the bootstrap password with the configured BCrypt encoder; never log the password or include it in exceptions. Supply non-production-only bootstrap values in test configuration.
- [ ] **Step 3: Replace in-memory/LDAP-only authentication wiring.** Configure a `DaoAuthenticationProvider` using `UsuarioAppDetailsService` and BCrypt. Do not keep the known in-memory demo passwords as a fallback; a missing account must fail closed.
- [ ] **Step 4: Run focused tests and commit.** Run `mvn -B -f 03_BACKEND_SPRINGBOOT/pom.xml -Dtest=UsuarioBootstrapRunnerTest,UsuarioAppDetailsServiceTest test`; verify password matching and startup failure paths.

### Task 3: Session, CSRF, Login, Password Change, and API Authorization

**Files:**
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/AutenticacionController.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/auth/LoginRequest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/auth/CambioPasswordRequest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/auth/UsuarioSesionResponse.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/web/controller/AutenticacionControllerTest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/security/SecurityConfigTest.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/security/SecurityConfig.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/IncidenteService.java`

**Interfaces:**
- `LoginRequest(String email, String password)`.
- `CambioPasswordRequest(String currentPassword, String newPassword)`.
- `UsuarioSesionResponse(Long id, String email, String nombre, RolUsuario rol, boolean debeCambiarPassword)`.
- `AutenticacionController` exposes the five auth routes in the API contract. Successful login saves the `SecurityContext` to the HTTP session; no password/hash is serialized.

- [ ] **Step 1: Write MockMvc security tests.** Verify anonymous requests get `401`, correct login creates an authenticated session, bad credentials return generic `401`, state-changing requests without CSRF get `403`, logout invalidates the session, and a forced-change account cannot call operational endpoints.
- [ ] **Step 2: Configure stateful Spring Security.** Use `IF_REQUIRED` sessions and `HttpSessionSecurityContextRepository`; enable CSRF with a JSON-readable CSRF endpoint and `X-CSRF-TOKEN`; set session cookie `HttpOnly` and `SameSite=Strict`, with `Secure` enabled outside local HTTP. Remove HTTP Basic, wildcard CORS, and stateless policy.
- [ ] **Step 3: Implement login/profile/logout/password routes.** Authenticate through `AuthenticationManager`, explicitly persist the security context, return generic credential errors, invalidate session on logout, and require current password plus a 12-character minimum for password changes.
- [ ] **Step 4: Enforce account-state and role policy on the server.** Permit only CSRF/login/logout/profile/password-change while `debeCambiarPassword` is true. Keep all four roles read-authorized for entities/incidents/reports; limit entity writes to ADMIN/SUPERVISOR; incident creation to ADMIN/SUPERVISOR/OPERADOR; report generation to all roles; deny AUDITOR incident mutations and reject OPERADOR transitions to `CERRADO`.
- [ ] **Step 5: Update incident audit identity and run tests.** Remove the `"operador.ad"` fallback for authenticated requests; persist the authenticated email as actor. Run `AutenticacionControllerTest`, `SecurityConfigTest`, and `IncidenteControllerTest`; commit after all pass.

### Task 4: ADMIN User List/Create API

**Files:**
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/service/UsuarioCuentaService.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/controller/UsuarioAdminController.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/usuarios/CrearUsuarioRequest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/usuarios/UsuarioResumenResponse.java`
- Create: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/web/dto/usuarios/UsuarioCreadoResponse.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/service/UsuarioCuentaServiceTest.java`
- Create: `03_BACKEND_SPRINGBOOT/src/test/java/pe/gob/bcrp/sigir/web/controller/UsuarioAdminControllerTest.java`
- Modify: `03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/security/SecurityConfig.java`

**Interfaces:**
- `CrearUsuarioRequest(String email, String nombre, RolUsuario rol)`.
- `UsuarioResumenResponse(Long id, String email, String nombre, RolUsuario rol, boolean activo, boolean debeCambiarPassword, Instant creadoEn)`.
- `UsuarioCreadoResponse(UsuarioResumenResponse usuario, String passwordTemporal)`.
- `UsuarioCuentaService`: `List<UsuarioResumenResponse> listarUsuarios()` and `UsuarioCreadoResponse crearUsuario(CrearUsuarioRequest request, String actorEmail)`.

- [ ] **Step 1: Write failing service/controller tests.** Cover all four allowed roles, email normalization, duplicate email returning `409`, temporary password generation, BCrypt-only persistence, safe list response, and non-ADMIN `403` for both routes.
- [ ] **Step 2: Implement account service and DTOs.** Generate a 24-character password with `SecureRandom` from an unambiguous ASCII alphabet; set `debeCambiarPassword=true`; persist only BCrypt; return the plaintext only in the create response. Never log the response.
- [ ] **Step 3: Implement ADMIN-only list/create endpoints.** Use Bean Validation for valid email, nonblank name, role enum, and bounded name length; return `201` on create and a generic conflict response on duplicate.
- [ ] **Step 4: Run focused tests and commit.** Run `mvn -B -f 03_BACKEND_SPRINGBOOT/pom.xml -Dtest=UsuarioCuentaServiceTest,UsuarioAdminControllerTest test`; inspect serialized JSON to assert it has no `passwordHash`.

### Task 5: Frontend API Client, Login, and Forced Password Change

**Files:**
- Create: `04_FRONTEND_UI/js/api-client.js`
- Create: `04_FRONTEND_UI/cambiar-password.html`
- Create: `04_FRONTEND_UI/js/cambiar-password.js`
- Modify: `04_FRONTEND_UI/login.html`
- Modify: `04_FRONTEND_UI/js/auth-rbac.js`
- Modify: `04_FRONTEND_UI/js/app.js`
- Modify: `04_FRONTEND_UI/js/reportes.js`
- Modify: `04_FRONTEND_UI/index.html`
- Modify: `04_FRONTEND_UI/infraestructura.html`
- Modify: `04_FRONTEND_UI/auditoria.html`
- Modify: `04_FRONTEND_UI/reportes.html`

**Interfaces:**
- `ApiClient.request(path, options): Promise<Response>` uses a same-origin `/api/v1` URL and `credentials: "same-origin"`, obtains/refreshes the CSRF token, and adds the configured CSRF header to non-GET/HEAD requests. It returns the native `Response` so callers can read JSON or download blobs.
- `AuthRBAC.loadCurrentUser()`, `AuthRBAC.login(email, password)`, `AuthRBAC.logout()`, and `AuthRBAC.requireSession()` consult `/api/v1/auth/*`; role in local storage/session storage is never authoritative.

- [ ] **Step 1: Remove demo behavior and verify syntax.** Remove `CREDENCIALES_DEMO`, client-side password hashing as a login mechanism, random OTP, quick profile login, fake domain/role claims, and client-only session creation. Confirm `node --check 04_FRONTEND_UI/js/auth-rbac.js` succeeds after the removal.
- [ ] **Step 2: Add the CSRF-aware API client.** Fetch the CSRF token before login, use the Nginx same-origin API path, attach CSRF header for state-changing requests, preserve response bodies for JSON/blob callers, and never write passwords/tokens to browser storage or console.
- [ ] **Step 3: Connect login/logout/profile to the backend.** Simplify the login form to email/password, show generic credential errors and loading state, then route from the returned `debeCambiarPassword` flag. Load user identity from `/me` on protected pages.
- [ ] **Step 4: Implement forced password change.** Build a focused accessible form with current password, new password, confirmation, 12-character minimum, clear validation, success redirect, and no operational links until the backend reports the flag cleared.
- [ ] **Step 5: Migrate existing API consumers to session/CSRF auth.** Replace direct `fetch` calls and hard-coded `Authorization`/Basic credentials in `app.js` and `reportes.js` with `ApiClient.request`; make the health request same-origin without requiring authentication. Load `api-client.js` before `auth-rbac.js` and page scripts in `index.html`, `infraestructura.html`, `auditoria.html`, and `reportes.html`. Preserve report downloads and timeout/abort behavior.
- [ ] **Step 6: Run static checks and commit.** Run `node --check` on all changed JavaScript; search the frontend for `Authorization`, `CREDENCIALES_DEMO`, and Basic credentials and confirm no authentication secrets remain. Verify anonymous/expired sessions return to login without displaying a false logged-in state.

### Task 6: Intuitive ADMIN Account Management UI

**Files:**
- Create: `04_FRONTEND_UI/usuarios.html`
- Create: `04_FRONTEND_UI/js/usuarios.js`
- Modify: `04_FRONTEND_UI/index.html`
- Modify: `04_FRONTEND_UI/infraestructura.html`
- Modify: `04_FRONTEND_UI/auditoria.html`
- Modify: `04_FRONTEND_UI/reportes.html`

**Interfaces:**
- The page calls `GET /api/v1/admin/users` and `POST /api/v1/admin/users` through `ApiClient`.
- Account creation sends only `{email, nombre, rol}`; the response's `passwordTemporal` is rendered once and discarded when the page is left/refreshed.

- [ ] **Step 1: Build the account page structure.** Add a clear page heading, one primary “Crear usuario” action, responsive account table/cards with name/email/role/status, and distinct loading, empty, and recoverable error states.
- [ ] **Step 2: Add the accessible create form.** Include name, email, and role select; validate before submit; prevent double submit; display field-specific server validation errors without losing safe field values.
- [ ] **Step 3: Show the temporary password once.** After a successful create, show a prominent one-time panel and copy button with clipboard fallback; do not persist the password or put it in a URL/log. Dismissing/navigating away permanently removes it from the UI.
- [ ] **Step 4: Add ADMIN-only navigation and session identity.** Add “Usuarios” to the user menu only for `ADMIN`; remove the demo “Cambiar rol” menu action from all NOC pages; verify the page through `/me` and redirect non-admin users. Keep only a display-permission map for UI affordances; treat backend `403` as authoritative even if the UI was edited.
- [ ] **Step 5: Verify responsive/accessibility behavior and commit.** Check keyboard order, visible focus, labels/error associations, narrow-screen layout, long email/name wrapping, and all page scripts with `node --check`.

### Task 7: Environment and Regression Tests

**Files:**
- Modify: `05_DESPLIEGUE_Y_SCRIPTS/docker-compose.yml`
- Modify: `05_DESPLIEGUE_Y_SCRIPTS/.env.example`
- Modify: `05_DESPLIEGUE_Y_SCRIPTS/README.md`
- Modify: `02_BASE_DE_DATOS/README.md`
- Modify: `README.md`
- Modify: `03_BACKEND_SPRINGBOOT/src/test/resources/application.yml`

- [ ] **Step 1: Document a safe bootstrap configuration and lifecycle.** Add blank `SIGIR_BOOTSTRAP_ADMIN_EMAIL` and `SIGIR_BOOTSTRAP_ADMIN_PASSWORD` entries to `.env.example`; pass them through Compose as optional empty values because an already-bootstrapped database must restart without resetting its admin. Explain first-admin setup, admin-only user creation, temporary-password delivery/change, role matrix, CSRF/session behavior, and that this is a local academic prototype rather than BCRP identity infrastructure. Never add actual credentials to tracked files.
- [ ] **Step 2: Add regression tests for existing flows.** Verify entity/incident/report reads remain available to authenticated roles, write restrictions match the matrix, actuator health remains public as configured, and the old unauthenticated demo path no longer grants access. Exercise session/CSRF on the report and incident mutation paths previously using HTTP Basic.
- [ ] **Step 3: Run the complete backend and frontend checks.** Run `mvn -B -f 03_BACKEND_SPRINGBOOT/pom.xml clean verify` and `node --check` for changed scripts; confirm reports remain under the normal Maven target directory and no frontend API caller retains Basic auth.
- [ ] **Step 4: Commit the configuration and regression-test deliverable.** Keep all local secret values out of the commit.

### Task 8: Backup, Local Migration, and Browser Verification

**Files:**
- No source file is modified in this task unless a test failure identifies a task-scoped defect.
- Runtime target: the already-running Compose project and its existing PostgreSQL volume.

- [ ] **Step 1: Inspect active deployment configuration.** Read the running container labels for project name, working directory, and Compose files; verify every Compose file exists. Do not start a parallel stack or guess deployment flags.
- [ ] **Step 2: Create and verify a database backup.** Use the actual running DB container's environment internally to run `pg_dump -Fc`; store the dump outside Git, confirm it is nonempty, list it with `pg_restore --list`, and generate/check SHA-256. Do not print database environment values.
- [ ] **Step 3: Configure only the local bootstrap values.** Confirm `.env` is ignored by Git; set the user's chosen bootstrap admin email and a generated strong local password without displaying any existing environment secrets. Do not overwrite an existing account or password.
- [ ] **Step 4: Apply the additive migration and rebuild only application services.** Use the verified Compose project/files; rebuild backend and frontend without `down -v`, volume deletion, database recreation, or rerunning the destructive bootstrap DDL. Stop if any required Compose overlay is missing.
- [ ] **Step 5: Verify database and runtime.** Check Flyway V1 success, the existing six business tables/data still exist, the admin account authenticates, an ADMIN can create a user, a temporary user is forced to change password, non-admin create gets `403`, health is `UP`, and the account list reflects persisted rows after reload.
- [ ] **Step 6: Browser smoke and handoff.** Open the local console, exercise login → first-login password change → ADMIN account creation → logout/login with new account, inspect console/network errors, then report the local URL and how to securely access the bootstrap credentials.

### Task 9: Course Evidence and Operational Documentation

**Files:**
- Create: `01_DOCUMENTACION_TECNICA/REPORTE_PRUEBAS_SEGURIDAD_AUTENTICACION.md`
- Modify: `01_DOCUMENTACION_TECNICA/EVIDENCIAS_PROYECTO_FINAL.md`
- Modify: `01_DOCUMENTACION_TECNICA/PLAN_MONITOREO_Y_OBSERVABILIDAD.md`
- Modify: `01_DOCUMENTACION_TECNICA/PLAN_MANTENIMIENTO_Y_BACKUPS.md`
- Modify: `01_DOCUMENTACION_TECNICA/SIGIR_BCRP_Guion_Sustentacion_Semana_18.md`

- [ ] **Step 1: Record only this branch's verified results.** Capture commit/version, environment, exact Maven and browser-check commands, test counts, migration result, and deployment outcome from Tasks 7–8. Keep historical `main` and PR #12 results clearly attributed to their original revisions.
- [ ] **Step 2: Write the authentication security test report.** Record scope, test environment, test concepts and tools actually used, and passed/failed cases for password hashing, generic login failure, CSRF, session invalidation, forced password change, role enforcement, and safe response/log handling. Distinguish automated regression tests from penetration testing; do not claim a pentest or external scan was run.
- [ ] **Step 3: Update the rubric evidence matrix.** Map each criterion—software/security testing, Maven/server deployment, monitoring (structured logs, health and performance metrics), maintenance (cron, backups and scripts), and final-product completeness/coherence/practices—to concrete code, documents, and verified evidence. Attribute the 60% testing, 70% security, and 80% deployment milestones only where the corresponding deliverables substantiate them; do not copy metrics or test counts from another branch.
- [ ] **Step 4: Update monitoring and maintenance guidance.** State that passwords, hashes, temporary passwords, session IDs, and CSRF tokens must not enter logs; document auth failure/authorization-denial signals only if the implementation emits them. Add the additive user-table migration to the existing backup-before-schema-change and isolated-restore procedure.
- [ ] **Step 5: Update the oral defense script.** Add a concise explanation of the account flow, role enforcement, tests, migration/deployment, monitoring, and maintenance evidence while preserving the existing approximately 10-minute duration and speaker assignments. Do not claim testing or operational results that were not observed.
- [ ] **Step 6: Review claims and commit.** Confirm documentation matches the implemented code and distinguishes configured controls, automated tests, and observed runtime evidence; do not claim institutional/BCRP production readiness.

## Subagent Execution Boundaries

- Use a fresh coding subagent for Tasks 1–4 (backend persistence, authentication, authorization, account API) and require it to run focused Maven tests and report exact changed files.
- Use a separate fresh coding subagent for Tasks 5–6 (frontend authentication and account UX), consuming the API contract above and touching only `04_FRONTEND_UI`.
- Use a third fresh subagent for Task 7 Step 1 (bootstrap configuration and lifecycle docs), limited to the five documented Compose/example/README files. It must not inspect `.env`, touch runtime systems, or write test-result claims.
- Use a fourth fresh subagent for Task 9 after Tasks 7–8 complete; provide only verified test/deployment outputs and the existing evidence/monitoring/maintenance documents. It must not infer results, handle secrets, or touch application code.
- Run both code streams in separate worktrees/branches or sequentially if the host cannot isolate file changes; do not allow overlapping edits to shared files.
- The parent agent owns Task 7 Steps 2–4, integration review, Task 8 backup/runtime migration/deployment/browser validation, and all final integration checks. Do not delegate database backup/restore or expose `.env` values to a subagent.
- After each subagent, inspect its diff, run its focused tests, resolve contract drift before proceeding, and do not accept changes that store authority in browser storage or bypass CSRF.
