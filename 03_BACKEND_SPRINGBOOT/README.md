# ⚙️ 03_BACKEND_SPRINGBOOT — API Core & Motor Regulador BCRP

Módulo backend empresarial desarrollado bajo **Java 17 LTS** y **Spring Boot 3.2.3**, aplicando principios de **Clean Architecture**, el patrón **MVC**, el patrón **DAO** y los principios **SOLID**.

---

## 🏛️ 1. Arquitectura de Paquetes (`pe.gob.bcrp.sigir`)

```text
pe.gob.bcrp.sigir/
├── 📁 domain/                 # Entidades JPA y Enumeraciones del Dominio
│   ├── Incidente.java         # Entidad principal con ciclo de vida y SLA
│   ├── EntidadFinanciera.java # Catálogo regulatorio de participantes (BCP, BBVA, etc.)
│   ├── HistorialEstado.java   # Bitácora inmutable append-only
│   ├── EstadoIncidente.java   # Enum: REGISTRADO, EN_EVALUACION, MITIGADO, CERRADO
│   └── SeveridadIncidente.java# Enum: CRITICO, ALTO, MEDIO, BAJO
├── 📁 repository/             # Capa DAO (Data Access Object) con Spring Data JPA
│   ├── IncidenteRepository.java
│   ├── EntidadFinancieraRepository.java
│   └── HistorialEstadoRepository.java
├── 📁 service/                # Lógica de Negocio y Reglas Normativas
│   ├── IIncidenteService.java # Contrato de servicio desacoplado
│   ├── IncidenteService.java  # Implementación de transiciones y SLA
│   └── SftReportService.java  # Compilador plano SFT con firma SHA-256
├── 📁 web/                    # Capa de Presentación REST (MVC - Controller)
│   ├── controller/
│   │   ├── IncidenteController.java    # Endpoints /api/v1/incidentes
│   │   └── GlobalExceptionHandler.java # Manejo formal RFC 7807 ProblemDetail
│   └── dto/
│       ├── IncidenteRequestDTO.java    # Record inmutable con validación Jakarta
│       └── IncidenteResponseDTO.java   # Proyección limpia hacia clientes
├── 📁 worker/                 # Telemetría Concurrente Asíncrona
│   └── TelemetriaWorker.java  # ScheduledExecutorService (Polling cada 30s)
└── 📁 security/               # Seguridad y Control de Acceso
    └── SecurityConfig.java    # HTTP Basic + BCrypt + RBAC (OPERADOR / SUPERVISOR)
```

---

## 🔒 2. Seguridad y Perfiles de Acceso (RBAC)

* **Autenticación:** HTTP Basic respaldado por `BCryptPasswordEncoder` (factor de costo 10). En local se usan los usuarios de respaldo en memoria definidos en `SecurityConfig` (`operador.noc`, `supervisor.bcrp`, `admin.ti`).
* **Roles de Acceso** (`SecurityConfig`):
  * `OPERADOR`, `SUPERVISOR` y `ADMIN` acceden a `/api/v1/entidades/**`, `/api/v1/incidentes/**` y `/api/v1/reportes/**`. Hoy la API no diferencia permisos entre estos tres roles; cualquier otro rol recibe `403`.
  * Públicos: `/actuator/**`, `/v3/api-docs/**`, `/swagger-ui/**` y `/api/v1/auth/**`. En Nginx solo `/actuator/health` es público; el resto de `/actuator/*` se limita a loopback y redes privadas.
* **Manejo de Errores Estándar:** respuestas **RFC 7807** (`ProblemDetail`) con metadatos normativos BCRP para 400, 401, 403, 404, 409 y 500. Los `401`/`403` los emite `ProblemDetailSecurityHandler` (cadena de filtros) y el resto `GlobalExceptionHandler`.

---

## 🧪 3. Suite Automatizada de Pruebas y Cobertura (JUnit 5, Mockito, Spring Security Test, JaCoCo)

```bash
# Pruebas + reporte de cobertura + control de umbral (>= 65 % de líneas)
mvn clean verify
# Reporte HTML: target/site/jacoco/index.html
```

| Suite | Tests | Qué valida |
| :--- | :---: | :--- |
| `SecurityIntegrationTest` | 26 | Contexto Spring completo + H2: `401` sin credenciales o con credenciales inválidas, `403` por rol, `/actuator/health` público, errores RFC 7807 y rechazo de SQLi/XSS y de entradas mal formadas. |
| `IncidenteControllerTest` | 7 | Endpoints de incidentes y `ProblemDetail` del `GlobalExceptionHandler` (incluye que el 500 no filtre detalles internos). |
| `IncidenteServiceTest` | 3 | Registro manual, transición válida y rechazo de saltos de estado. |
| `EntidadFinancieraServiceTest` | 4 | Catálogo y semáforo de salud de entidades. |
| `ReporteAnaliticoServiceTest` | 3 | KPIs MTTR/MTTD e indisponibilidad. |
| `SftReportServiceTest` | 2 | Lote normativo y sellado SHA-256 (64 hex). |
| `TelemetriaWorkerTest` | 3 | Latencia normal, HTTP 503 y timeout de pasarela. |
| `MonitoringHealthTest` | 3 | Health indicator del Switch CCE, métricas y MDC. |

```text
[INFO] Tests run: 51, Failures: 0, Errors: 0, Skipped: 0
[INFO] All coverage checks have been met.
[INFO] BUILD SUCCESS
```

**Cobertura JaCoCo (2026-12-08):** líneas **75,3 %** (986/1309), instrucciones y ramas en `target/site/jacoco/index.html`. Sin `SecurityIntegrationTest` la cobertura era 64,9 %, por debajo del umbral.

> Surefire ejecuta las pruebas en un JVM *forkeado* (`surefire.forkCount=1`) porque JaCoCo necesita inyectar su agente. Si una ruta con caracteres Unicode impide el fork, `mvn test -Dsurefire.forkCount=0` ejecuta la suite, pero sin cobertura.

---

## 🚀 4. Compilación y Ejecución Local

### Prerrequisitos:
* **JDK:** Java Development Kit 17 LTS instalado (`java -version`).
* **Maven:** Apache Maven 3.9+ (`mvn -version`).
* **Base de Datos:** PostgreSQL 15 en ejecución en `localhost:5432` con esquema `bcrp_incident_db`.

### Comandos:
```bash
# Compilar proyecto sin tests
mvn clean package -DskipTests

# Ejecutar aplicación Spring Boot en puerto 8080
mvn spring-boot:run
```
Acceso a la API: `http://localhost:8080/api/v1/incidentes`

