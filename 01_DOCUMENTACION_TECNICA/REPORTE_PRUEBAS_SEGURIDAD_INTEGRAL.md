# Reporte Integral de Pruebas de Seguridad — SIGIR - BCRP

> **Taller de Pruebas de Seguridad (Issue #5)** · Backend, base de datos, frontend e infraestructura.  
> **Responsable:** Joel Leonardo Olaya Vivas (`@Leo95O`), Ingeniero de Software & QA.  
> **Fecha de ejecución:** 2026-12-08.  
> **Resultado:** 21 observaciones registradas, **17 levantadas (81 %)**; el umbral de la rúbrica es 70 %. Ningún hallazgo de severidad ALTA está abierto.

---

## 1. Alcance y método

| Capa | Qué se probó | Cómo |
| :--- | :--- | :--- |
| Backend (Spring Boot 3) | Autenticación, autorización por rol, manejo de errores, validación de entrada, inyección SQL/XSS | `SecurityIntegrationTest` (26 casos, contexto Spring + H2), `IncidenteControllerTest`, JaCoCo |
| Base de datos (PostgreSQL 15) | Bitácora inmutable, exposición de red | Revisión del DDL y de `docker-compose.yml` con el script de auditoría |
| Frontend (HTML/JS) | XSS en DOM, SRI de CDN, cabeceras meta, sesión | `04_FRONTEND_UI/SECURITY_AUDIT.md`, suite E2E Playwright, script de auditoría |
| Infraestructura y CI | Cabeceras Nginx, exposición de Actuator, secretos, dependencias, SAST | `security_scan_sigir.py`, OWASP Dependency-Check y CodeQL en `ci-security.yml` |

## 2. Conceptos y herramientas

| Herramienta / concepto | Uso en SIGIR |
| :--- | :--- |
| **OWASP Top 10 (2021)** | Marco de clasificación de las observaciones (A01 control de acceso, A03 inyección, A05 configuración, A06 componentes vulnerables, A09 registro). |
| **Spring Security Test** | `httpBasic(...)`, `user(...).roles(...)` y `@WithMockUser` para probar 401/403 contra la cadena de filtros real. |
| **JaCoCo** | Cobertura medida en `mvn verify`, con un mínimo de 65 % de líneas que detiene el build si no se cumple. |
| **RFC 7807 (`ProblemDetail`)** | Formato único de error; ahora también en 401/403 (`ProblemDetailSecurityHandler`). |
| **BCrypt** | Hash de contraseñas con factor de costo 10 (`BCryptPasswordEncoder`). |
| **DOMPurify + SRI** | Sanitización de HTML dinámico e integridad de scripts de CDN (`integrity="sha512-..."`). |
| **Trigger append-only PostgreSQL** | `trg_prohibir_mutacion_historial` bloquea `UPDATE`/`DELETE` en `historial_estados` con SQLSTATE `55000`. |
| **`security_scan_sigir.py`** | Auditoría estática propia: secretos, SRI, cabeceras, RBAC, BD y dependencias. Devuelve código de salida 1 si hay hallazgos ALTA. |
| **OWASP Dependency-Check** | CVE de dependencias Maven contra la NVD; el build falla con CVSS ≥ 9. |
| **GitHub CodeQL** | SAST de Java y JavaScript con el conjunto de consultas `security-extended`. |

## 3. Pipeline de seguridad (`.github/workflows/ci-security.yml`)

| Job | Gate |
| :--- | :--- |
| `build-and-test` | `mvn clean verify`: 51 tests JUnit 5 y cobertura de líneas ≥ 65 %. Publica los reportes JaCoCo y Surefire. |
| `security-audit` | `security_scan_sigir.py --json` (falla con hallazgos ALTA) y búsqueda de claves privadas. Strix opcional si existen sus secretos. |
| `owasp-dependency-check` | Falla con CVSS ≥ 9. **Requiere el secreto `NVD_API_KEY`**; sin él, el job emite un aviso y se omite. |
| `codeql-sast` | CodeQL `java-kotlin` y `javascript-typescript`; los resultados van a *Security → Code scanning*. |
| `e2e-fullstack` | Levanta el backend (H2) y el frontend estático y ejecuta `test_fullstack_sigir_e2e.py --fullstack`. |

## 4. Resultados de las pruebas automatizadas

| Prueba | Resultado (2026-12-08) |
| :--- | :--- |
| `mvn clean verify` | **51 tests, 0 fallos**, cobertura de líneas **75,3 %** (986/1309); antes: 24 tests y 64,9 % |
| `SecurityIntegrationTest` | 26/26: `401` sin credenciales o con credenciales inválidas, `403` por rol, endpoints públicos, RFC 7807 y SQLi/XSS |
| `security_scan_sigir.py` | Gate **APROBADO**: ALTA 0 · MEDIA 8 · BAJA 0 · OK 19 (antes: MEDIA 11 · BAJA 3 · OK 16) |
| E2E Fase 5 (`--fullstack`) | 4/4: health `UP`, scrape de Prometheus, `401` sin credenciales y `200` autenticado |

Comandos para reproducir:

```powershell
cd 03_BACKEND_SPRINGBOOT; mvn clean verify
```

```powershell
python 05_DESPLIEGUE_Y_SCRIPTS/security_scan_sigir.py --json security-scan-report.json
```

## 5. Observaciones levantadas, evidencia y estado

### 5.1 Backend, base de datos e infraestructura (Issues #4 y #5)

| ID | OWASP | Observación | Antes | Después / evidencia | Estado |
| :---: | :---: | :--- | :--- | :--- | :---: |
| SEG-01 | A09 | 401/403 sin cuerpo estructurado | Cuerpo vacío, `realm="Realm"` | `ProblemDetailSecurityHandler`: `application/problem+json` con metadatos BCRP · `SecurityIntegrationTest.respuesta401EsProblemDetail` / `respuesta403EsProblemDetail` | ✅ Levantada |
| SEG-02 | A03 | Path variable no numérica (`/incidentes/1 OR 1=1`) | HTTP 500 | HTTP 400 `malformed-request` · `pathVariableNoNumericaEsRechazada` | ✅ Levantada |
| SEG-03 | A03 | Fecha manipulada en filtros de `/reportes` | HTTP 500 (`DateTimeParseException`) | HTTP 400 · `fechaMalFormadaEnReportesEsRechazada` | ✅ Levantada |
| SEG-04 | A03 | JSON mal formado en `POST /incidentes` | HTTP 500 | HTTP 400 · `jsonMalFormadoEsRechazado` | ✅ Levantada |
| SEG-05 | A05 | El error 500 devolvía `ex.getMessage()`, con posible fuga de SQL o hosts internos | Detalle interno en la respuesta | Mensaje genérico; el detalle va al log con el *correlation id* · `testProblemDetail500NoFiltraDetallesInternos` | ✅ Levantada |
| SEG-06 | A01 | `/api/v1/telemetria/**` con `permitAll` sin controlador | Ruta pública reservada | Eliminada de los endpoints públicos (`SecurityConfig`) | ✅ Levantada |
| SEG-07 | A05 | Nginx publicaba todo `/actuator/*` (métricas, info) | `location /actuator/` abierto | Solo `/actuator/health` es público; el resto, limitado a loopback y redes privadas (`nginx.conf`) | ✅ Levantada |
| SEG-08 | A09 | El trigger append-only emitía `P0001` y no el `55000` documentado | `RAISE EXCEPTION` sin `ERRCODE` | `USING ERRCODE = '55000'` (`01_SCHEMA_DDL_POSTGRESQL.sql`) | ✅ Levantada |
| SEG-09 | A06 | Sin escaneo de CVE en dependencias | Sin herramienta | Job `owasp-dependency-check` (CVSS ≥ 9) | ✅ Levantada¹ |
| SEG-10 | — | Sin SAST en el pipeline | Solo `grep "PRIVATE KEY"` | Job `codeql-sast` (Java + JS, `security-extended`) | ✅ Levantada |
| SEG-11 | — | Sin pruebas de seguridad ni medición de cobertura | 0 tests de seguridad, cobertura 64,9 % no medida en CI | 26 tests de seguridad y JaCoCo ≥ 65 % en `verify` (75,3 %) | ✅ Levantada |

¹ El job queda activo en cuanto se registre el secreto `NVD_API_KEY`, que es gratuito en la NVD.

### 5.2 Frontend (remediado previamente, ver `04_FRONTEND_UI/SECURITY_AUDIT.md`)

| ID | OWASP | Observación | Remediación | Estado |
| :---: | :---: | :--- | :--- | :---: |
| SEG-12 | A03 | XSS en tablas dinámicas de `reportes.js` | `escapeHTML` + DOMPurify (§3.1 Vector 1) | ✅ Levantada |
| SEG-13 | A03 | Escape de comillas en atributos `onclick` | Escape de atributos (§3.1 Vector 2) | ✅ Levantada |
| SEG-14 | A03 | Resaltado inseguro en `command-palette.js` | Resaltado seguro (§3.1 Vector 3) | ✅ Levantada |
| SEG-15 | A03 | Inspector forense `incident-drawer.js` | Sanitización integral de campos (§3.1 Vector 4) | ✅ Levantada |
| SEG-16 | A08 | Digest SRI incorrecto de DOMPurify 3.0.9 | Hash `sha512` corregido en las 5 vistas (§7.2) | ✅ Levantada |
| SEG-17 | A07 | Sesión sin caducidad | TTL de sesión deslizante (§7.6) | ✅ Levantada |

### 5.3 Observaciones abiertas (severidad MEDIA, plan de acción)

| ID | OWASP | Observación | Evidencia (`security_scan_sigir.py`) | Acción propuesta | Estado |
| :---: | :---: | :--- | :--- | :--- | :---: |
| SEG-18 | A08 | `canvas-confetti@1.9.3` y `lucide@latest` sin SRI; `lucide` además usa una versión flotante | 4–5 vistas HTML | Fijar la versión de `lucide`, agregar `integrity="sha384-..."` o servir ambos localmente | ⏳ Abierta |
| SEG-19 | A05 | Nginx sin `Content-Security-Policy` | `nginx.conf` | Definir una CSP; exige retirar los `onclick` en línea de las vistas o usar `'unsafe-inline'` de forma transitoria | ⏳ Abierta |
| SEG-20 | A05 | CORS con origen `*` | `SecurityConfig.corsConfigurationSource` | Restringir a los orígenes del frontend por perfil (local/producción) | ⏳ Abierta |
| SEG-21 | A07 | Credenciales de demostración embebidas (`Bcrp2026!` en usuarios en memoria, contraseña LDAP por defecto en `application.yml`) | 4 ocurrencias | Externalizar a variables de entorno y cargar los usuarios en memoria solo en el perfil `local` | ⏳ Abierta |

Estas cuatro se dejaron abiertas a propósito: cambian el comportamiento del frontend o del entorno de demostración y requieren coordinación con el equipo (Frank y Fernando) antes de aplicarse.

## 6. Resumen

| Indicador | Valor |
| :--- | :---: |
| Observaciones registradas | 21 |
| Levantadas | 17 |
| Abiertas (MEDIA) | 4 |
| Abiertas (ALTA) | 0 |
| **Porcentaje de remediación** | **81 %** (≥ 70 % exigido) |
