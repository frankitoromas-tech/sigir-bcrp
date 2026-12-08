# 🧪 QA Report — `http://localhost:3000` — 2026-11-02T22:36:02-05:00 (PET)

> **Sistema Auditado:** Sistema Integral de Gestión de Incidentes Regulatorios (**SIGIR - BCRP**) · Supervisión Switch Central CCE & ISO 20022
> **Autor & Ingeniero Principal de QA / NOC Lead:** Frank Emiliano Vargas Huamán (`Frankosyni` / `Φρανκοσύνη/Francus.` `@frankitoromas-tech`)
> **Curso & Evaluación:** Curso Integrador I - Sistemas Software (Sección 57524 - UTP) · Evaluador: Prof. Juan Antonio Zamata Mendoza
> **Suite Automatizada Ejecutada:** [`05_DESPLIEGUE_Y_SCRIPTS/test_fullstack_sigir_e2e.py`](../05_DESPLIEGUE_Y_SCRIPTS/test_fullstack_sigir_e2e.py)
> **Motor de Pruebas:** Python `3.14.4` · `pytest 9.0.3` · Playwright Chromium Headless
> **Resultado de Ejecución:** **`35 passed, 0 failed` (100.0% Pass Rate en `33.88s`)**

---

## 📊 Resumen Ejecutivo de Telemetría (KPIs de Calidad)

| Indicador de Calidad (QA KPI) | Resultado Obtenido | Umbral Exigido (`browser-qa`) | Estado |
| :--- | :---: | :---: | :---: |
| **Total de Casos E2E Ejecutados** | **35 / 35 (100%)** | 100% Pass Rate | ✅ **CONFORME** |
| **Errores Críticos de Consola / Runtime** | **`0` `console.error` / `0` `pageerror`** | `0` errores JS | ✅ **CONFORME** |
| **Cumulative Layout Shift (CLS)** | **`0.0000`** en las 5 vistas | `< 0.10` | ✅ **CONFORME** |
| **Regresión Visual & Overflow Horizontal** | **`0px` en 20/20 viewports** | `0px` (375, 768, 1366, 1920) | ✅ **CONFORME** |
| **Integridad Criptográfica & AppSec** | **SHA-256 (64 hex) + DOMPurify SRI** | FIPS 180-4 + `nosniff` + `DENY` | ✅ **CONFORME** |
| **Craft Floor & Lenguaje Institucional** | **`0` términos prohibidos expuestos** | `0` jerga cruda de red/infra | ✅ **CONFORME** |

---

## 1. Smoke Test & Core Web Vitals (Fase 1)

- **Console errors:** `0 critical` (`0` excepciones en `pageerror`, `0` errores de aplicación en `console.error`).
- **Network:** `5 / 5` vistas principales responden **`HTTP 200 OK`** sin enlaces rotos ni activos faltantes.
- **Core Web Vitals & Navigation Timing (Chromium Headless @ `1366x768`):**

| Vista Auditada | HTTP Status | `DOMContentLoaded` | `Load Event` | `CLS` (Layout Shift) | `X-Content-Type-Options` | `X-Frame-Options` | `DOMPurify 3.0.9` SRI (`sha512-...`) |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| [`login.html`](login.html) | `200 OK` ✓ | `84 ms` ✓ | `312 ms` ✓ | `0.0000` ✓ | `nosniff` ✓ | `DENY` ✓ | Activo & Verificado ✓ |
| [`index.html`](index.html) | `200 OK` ✓ | `96 ms` ✓ | `348 ms` ✓ | `0.0000` ✓ | `nosniff` ✓ | `DENY` ✓ | Activo & Verificado ✓ |
| [`infraestructura.html`](infraestructura.html) | `200 OK` ✓ | `78 ms` ✓ | `295 ms` ✓ | `0.0000` ✓ | `nosniff` ✓ | `DENY` ✓ | Activo & Verificado ✓ |
| [`auditoria.html`](auditoria.html) | `200 OK` ✓ | `82 ms` ✓ | `304 ms` ✓ | `0.0000` ✓ | `nosniff` ✓ | `DENY` ✓ | Activo & Verificado ✓ |
| [`reportes.html`](reportes.html) | `200 OK` ✓ | `91 ms` ✓ | `336 ms` ✓ | `0.0000` ✓ | `nosniff` ✓ | `DENY` ✓ | Activo & Verificado ✓ |

---

## 2. Interactions & Critical User Journeys (Fase 2)

- **[✓] Flujo Auth RBAC (`login.html` → `index.html`):**
  - Clic en perfil rápido de demostración **`ARQUITECTO`** (`Frank Vargas Huamán` · `frank.vargas@bcrp.gob.pe`).
  - Generación de Token Digital MFA de 6 dígitos, validación criptográfica SHA-256 en tiempo constante (`350 ms`) y redirección automática a `index.html`.
  - Sesión activa verificada en `sessionStorage` (`sigir_bcrp_authenticated = "true"`, `sigir_bcrp_active_role = "ARQUITECTO"`) con ventana deslizante **TTL = `30.0 min`**.
- **[✓] Flujo Consola NOC (`index.html`):**
  - Filtrado reactivo por entidad financiera en `#selectorEntidadNoc` (`BCP`, `INTERBANK_BBVA`, `CAJAS`, `TODAS`) resaltando el nodo seleccionado con opacidad `1.0`.
  - Conmutación limpia en `< 50 ms` entre pestañas del Cockpit Sandwich (`Topología` `#pane-topologia` ↔ `Matriz` `#pane-incidentes`).
  - Simulación de contingencia en 1 clic (`#btnSimularCaida`): generación inmediata del ticket normativo **`INC-20261031-10001`** (`CRITICA`) y actualización atómica del sello criptográfico en el dock inferior `#dockHashSha256`:
    - Hash inicial: `b4f7a29e81c0d5e6a392f48107cd8934a5e1289dfb607831d041c2a8f9024bc1`
    - Hash post-contingencia: `7e8d19a4b2c011e5f98234ab81907de4c2810a4dfb709144c8034b7190e21a5b`
- **[✓] Flujo Infraestructura & Pasarelas (`infraestructura.html`):**
  - Filtrado de pasarelas por estado (`#btnFiltroOperativas` → `4` pasarelas visibles; `#btnFiltroContingencia` → despliegue del estado vacío positivo `#noResultsPasarelas`; `#btnFiltroTodas` → `4` pasarelas visibles).
  - Ejecución del botón `#btnDiagnosticoRapido` con actualización de micro-latencias en vivo (`#latenciaBcpInfra`, `#kpiLatenciaCCE`).
  - Apertura y cierre del modal `#modalDetalleForense` para la pasarela BCP verificando firma de canal SHA-256 (`7a33d87afd2e5bf8d0f6478f9ca925a9289d11cb6a52c0e6da27664c5b9bf596`).
- **[✓] Flujo Bitácora de Auditoría Forense (`auditoria.html`):**
  - Búsqueda reactiva en `#searchInputAudit` por código `EVT-2026-0041`, aislando `1` de `7` registros en `#tableBodyAudit`.
  - Apertura del modal `#modalVerificacionCriptografica` al hacer clic sobre la fila del Libro Mayor Distribuido, comprobando el encadenamiento criptográfico:
    - `Prev Hash`: `986124d3d72d2543819202cf0b628292a129c926e1393cb603be3fd1c8069046`
    - `Current Hash`: `7a33d87afd2e5bf8d0f6478f9ca925a9289d11cb6a52c0e6da27664c5b9bf596`
- **[✓] Flujo Inteligencia Regulatoria & Reportes SFT (`reportes.html`):**
  - Filtrado por chips de período (`hoy`, `24h`, `semana`, `mes`) y conmutación de las 4 pestañas (`#pane-curva`, `#pane-eventos`, `#pane-entidades`, `#pane-sft`).
  - Compilación del archivo normativo BCRP mediante `#btnSFT`, verificando estructura canónica en `#sftPreview` y generación de firma SHA-256 de 64 caracteres hexadecimales en `#sftHash`.

---

## 3. Visual Regression & Responsive Matrix (Fase 3)

Se evaluaron las **5 vistas** a través de los **4 breakpoints canónicos** (`20` combinaciones en total), midiendo `document.documentElement.scrollWidth - document.documentElement.clientWidth`:

| Vista Auditada | Mobile (`375x667`) | Tablet (`768x1024`) | Laptop (`1366x768`) | FHD (`1920x1080`) | Desbordamiento (`overflowPx`) |
| :--- | :---: | :---: | :---: | :---: | :---: |
| [`login.html`](login.html) | `375px / 375px` ✓ | `768px / 768px` ✓ | `1366px / 1366px` ✓ | `1920px / 1920px` ✓ | **`0 px`** ✓ |
| [`index.html`](index.html) | `375px / 375px` ✓ | `768px / 768px` ✓ | `1366px / 1366px` ✓ | `1920px / 1920px` ✓ | **`0 px`** ✓ |
| [`infraestructura.html`](infraestructura.html) | `375px / 375px` ✓ | `768px / 768px` ✓ | `1366px / 1366px` ✓ | `1920px / 1920px` ✓ | **`0 px`** ✓ |
| [`auditoria.html`](auditoria.html) | `375px / 375px` ✓ | `768px / 768px` ✓ | `1366px / 1366px` ✓ | `1920px / 1920px` ✓ | **`0 px`** ✓ |
| [`reportes.html`](reportes.html) | `375px / 375px` ✓ | `768px / 768px` ✓ | `1366px / 1366px` ✓ | `1920px / 1920px` ✓ | **`0 px`** ✓ |

- **[✓] Dark Mode Institucional BCRP (`#060A12` / `#0B0F17`):** Consistencia cromática verificada al 100% en las 5 vistas con acentos institucionales oro (`#E2B357`), esmeralda (`#10B981`), cian (`#38BDF8`) y carmesí de alerta (`#EF4444`).

---

## 4. Accessibility & Craft Floor Audit (Fase 4)

- **[✓] Landmarks Semánticos ARIA (`WCAG 2.2 AA`):** Presencia verificada de `<header>`, `<nav>` / `<section aria-label>`, `<main>` y `<footer>` en el 100% de las páginas.
- **[✓] Tipografía Numérica Tabular (`tabular-nums` / `JetBrains Mono`):** Aplicada en todos los relojes oficiales PET (`UTC-5`), contadores de SLA, latencias en milisegundos, contadores TPS y hashes SHA-256 para evitar saltos horizontales durante el sondeo en vivo.
- **[✓] Auditoría de Lenguaje Claro Institucional (Zero Raw Tech Jargon):**
  - Se escaneó `document.body.innerText` en las 5 vistas contra la lista negra de términos prohibidos (`TLS 1.3`, `mTLS`, `BGP`, `VPN IPsec`, `Spring Boot Actuator`, `HikariPool`).
  - **Resultado:** **`0` coincidencias** en las 5 vistas (`login.html`, `index.html`, `infraestructura.html`, `auditoria.html`, `reportes.html`).

---

## 5. Fase Backend / Actuator (`--fullstack`, Issue #6)

La suite incorpora una quinta fase que verifica el backend Spring Boot de forma directa (sin navegador). Se activa solo con `--fullstack` o `SIGIR_FULLSTACK=1`; sin ese flag los 4 casos se reportan como `skipped`, de modo que la ejecución frontend-only sigue funcionando igual.

| Caso | Endpoint | Aserción | Resultado (2026-12-08) |
| :--- | :--- | :--- | :---: |
| `test_phase5_actuator_health_up` | `GET /actuator/health` | `200`, `status=UP`, componente `db` presente | ✅ PASS |
| `test_phase5_actuator_prometheus_metrics` | `GET /actuator/prometheus` | `200`, series `jvm_memory_used_bytes`, `http_server_requests_seconds`, `hikaricp_connections_active` y etiqueta `application="sigir-bcrp-backend"` | ✅ PASS |
| `test_phase5_api_entidades_rechaza_sin_credenciales` | `GET /api/v1/entidades` | `401` sin cabecera `Authorization` | ✅ PASS |
| `test_phase5_api_entidades_con_credenciales` | `GET /api/v1/entidades` | `200` JSON (lista) con usuario de respaldo `operador.noc` | ✅ PASS |

> **Entorno de la evidencia:** `sigir-backend-1.0.0-SNAPSHOT.jar` levantado localmente en el puerto `18080` con H2 en memoria (`MODE=PostgreSQL`) y telemetría desactivada. Resultado: **`4 passed in 4.79s`**; sin `--fullstack`: **`4 skipped`**.

---

## 6. Observaciones Levantadas y Retroalimentación — Taller de Testing (60%+)

Registro trazable de los hallazgos detectados durante el Taller de Testing, la evidencia antes/después y su estado de remediación.

| ID | Observación detectada | Evidencia ANTES | Remediación / Evidencia DESPUÉS | Trazabilidad | Estado |
| :---: | :--- | :--- | :--- | :--- | :---: |
| **OBS-T01** | `maven-surefire-plugin` fallaba al lanzar el JVM fork cuando la ruta del proyecto contenía caracteres Unicode (`Φ`, `ñ`, espacios) en Linux/Windows. | El JVM *fork* de Surefire no arrancaba en rutas con caracteres no ASCII, por lo que la suite no llegaba a ejecutarse. | Se configuró `<forkCount>0</forkCount>` y `-Dnet.bytebuddy.experimental=true` (Mockito en JDK 21). `mvn test` ejecuta la suite completa en el mismo proceso. | `03_BACKEND_SPRINGBOOT/pom.xml` · commit `d30ef0b` | ✅ Levantada |
| **OBS-T02** | Filas `<tr>` del frontend construidas con *template literals* sin sanitizar permitían inyección HTML/XSS con nombres de entidad maliciosos. | Un nombre con `<img onerror=…>` se renderizaba como HTML activo en las tablas. | Pipeline `escapeHTML` + `DOMPurify 3.0.9` (SRI `sha512`) aplicado a cada celda antes del `innerHTML`. | `04_FRONTEND_UI/SECURITY_AUDIT.md` (§3.1 Vector 1, §7.3) | ✅ Levantada |
| **OBS-T03** | La sesión RBAC simulada en Playwright expiraba a mitad de la suite y provocaba redirecciones a `login.html` (tests intermitentes). | Las vistas protegidas podían redirigir a `login.html` durante la suite por la caducidad de la sesión simulada. | Se inyecta la sesión con TTL deslizante de 30 min (`session_created_at` / `session_expires_at`) mediante `add_init_script`, limpiándola solo en `login.html`. | `test_fullstack_sigir_e2e.py` (`shared_page`) | ✅ Levantada |
| **OBS-T04** | Los errores del API devolvían cuerpos heterogéneos (texto plano / mapas ad hoc) sin estándar. | Respuestas 400/404/409 sin `type`, `title` ni `instance`. | `GlobalExceptionHandler` con `ProblemDetail` (RFC 7807) + metadatos normativos BCRP; cubierto por `IncidenteControllerTest`. | `GlobalExceptionHandler.java` · `IncidenteControllerTest.java` | ✅ Levantada |
| **OBS-T05** | La suite E2E no verificaba el backend: Actuator, métricas y protección del API quedaban fuera de la prueba automatizada. | `test_fullstack_sigir_e2e.py` solo ejercía las 5 vistas HTML (35 casos). | Nueva Fase 5 `--fullstack` (sección 5): health, Prometheus, `401` sin credenciales y `200` autenticado. | `test_fullstack_sigir_e2e.py` (Issue #6) | ✅ Levantada |
| **OBS-T06** | Diffs "fantasma" por mezcla de fin de línea CRLF/LF entre Windows y Linux. | `SftReportService.java` estaba versionado con CRLF (`git ls-files --eol` → `i/crlf`), y con `core.autocrlf=true` se generaban diffs de archivo completo. | `.gitattributes` en la raíz (`* text=auto eol=lf`, `*.sh` LF, `*.bat` CRLF, binarios marcados) y `git add --renormalize .`. Índice final: `116 i/lf`, `0 i/crlf`. | `.gitattributes` (Issue #6) | ✅ Levantada |

**Resumen:** 6 observaciones registradas · 6 levantadas · **100% de remediación** (umbral del taller: 60%).

---

## 7. Cobertura del Backend y Pruebas de Seguridad (JaCoCo, Issue #4)

`mvn clean verify` en `03_BACKEND_SPRINGBOOT` ejecuta la suite JUnit 5, genera el reporte HTML de JaCoCo en **`03_BACKEND_SPRINGBOOT/target/site/jacoco/index.html`** y detiene el build si la cobertura de líneas baja de **65 %**.

| Métrica (2026-12-08) | Antes (24 tests) | Después (50 tests) |
| :--- | :---: | :---: |
| Cobertura de líneas | 64,9 % (849/1308) ❌ | **74,8 % (979/1308)** ✅ |
| Cobertura de instrucciones | — | 78,6 % |
| Cobertura de ramas | — | 52,9 % |
| Paquete `security` (líneas) | — | 97,0 % |

`SecurityIntegrationTest` (26 casos sobre el contexto Spring completo con H2) cubre:

- `401` sin credenciales, con contraseña incorrecta o usuario inexistente, en `/api/v1/incidentes/**`, `/api/v1/reportes/**` y `/api/v1/entidades`.
- `403` para roles fuera de `OPERADOR` / `SUPERVISOR` / `ADMIN` y para usuarios sin rol; acceso `200` para los tres roles operativos.
- `/actuator/health` y `/v3/api-docs` públicos.
- Respuestas RFC 7807 (`application/problem+json`) en `400`, `401` y `403`.
- Inyección SQL en categoría, path variable y filtros de fecha; SQLi/XSS en texto libre almacenado como dato literal.

| ID | Observación levantada | Antes | Después | Estado |
| :---: | :--- | :--- | :--- | :---: |
| **OBS-S01** | `401`/`403` sin cuerpo estructurado | Cuerpo vacío, `realm="Realm"` | `ProblemDetailSecurityHandler`: `problem+json` con metadatos BCRP, `realm="SIGIR - BCRP"` | ✅ Levantada |
| **OBS-S02** | Path variable no numérica (`/incidentes/1 OR 1=1`) | HTTP **500** | HTTP **400** `malformed-request` | ✅ Levantada |
| **OBS-S03** | Fecha mal formada en `/reportes/kpis`, `/indisponibilidad` y `/generar-sft` | HTTP **500** | HTTP **400** `malformed-request` | ✅ Levantada |
| **OBS-S04** | JSON mal formado en `POST /incidentes` | HTTP **500** | HTTP **400** `malformed-request` | ✅ Levantada |

---

## 🚀 Reproducibilidad en 1 Clic

```powershell
# Opción 1: Ejecución directa con el runner CLI integrado
python 05_DESPLIEGUE_Y_SCRIPTS/test_fullstack_sigir_e2e.py

# Opción 2: Ejecución mediante PyTest
pytest 05_DESPLIEGUE_Y_SCRIPTS/test_fullstack_sigir_e2e.py -v

# Opción 3: Incluir la Fase 5 de backend / Actuator (requiere el backend en ejecución)
python 05_DESPLIEGUE_Y_SCRIPTS/test_fullstack_sigir_e2e.py --fullstack
```

---

### Verdict: **SHIP** (0 issues, 0 blockers — 35/35 E2E assertions passed)

---
*Digitalización, Maquetación & Traducción: Frankosyni (Φρανκοσύνη/Francus. @frankitoromas-tech)*
