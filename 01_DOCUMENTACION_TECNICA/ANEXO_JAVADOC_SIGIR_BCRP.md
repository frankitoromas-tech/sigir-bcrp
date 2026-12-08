# Anexo: Documentación Técnica del Código (Javadoc) — SIGIR - BCRP

> **Anexo obligatorio** (consigna oficial, Sección 6: *Documentación de Código*). Issue #10.  
> **Responsable:** Joel Leonardo Olaya Vivas (`@Leo95O`) — Ingeniero de Software & QA.  
> **Alcance:** backend Spring Boot 3 / Java 17 (`03_BACKEND_SPRINGBOOT`), 11 paquetes, 35 tipos públicos, 401 métodos y constructores públicos documentados.

## 1. Cómo generar el portal HTML

La documentación se genera con `maven-javadoc-plugin`, configurado en `03_BACKEND_SPRINGBOOT/pom.xml` con *doclint* estricto (`all,-missing`) y `failOnError=true`: un comentario mal formado, una referencia `{@link}` rota o un `@param` inexistente detienen el build.

```powershell
cd 03_BACKEND_SPRINGBOOT
mvn javadoc:javadoc
```

Resultado: `03_BACKEND_SPRINGBOOT/target/site/apidocs/index.html` (portal navegable con índice, árbol de clases y buscador). La carpeta `target/` no se versiona: el portal se regenera en cada máquina o en CI.

| Verificación | Resultado |
| :--- | :--- |
| `mvn javadoc:javadoc` | `BUILD SUCCESS`, 0 errores y 0 advertencias de doclint |
| Grupos del portal | *Dominio y Persistencia* · *Servicios y Procesos de Negocio* · *API REST, Seguridad y Observabilidad* |
| Convención | Javadoc en español; `@param`, `@return` y `@throws` en métodos públicos; `package-info.java` por paquete |

## 2. Resumen estructurado por paquete

### `pe.gob.bcrp.sigir`

Paquete raíz de SIGIR - BCRP, Sistema Integral de Gestión de Incidentes Regulatorios para el Switch CCE del Banco Central de Reserva del Perú (Circular BCRP N.° 0014-2023).

| Tipo | Clase | Públicos | Descripción |
| :--- | :--- | :---: | :--- |
| class | `SigirApplication` | 1 | Clase de arranque de SIGIR - BCRP, Sistema Integral de Gestión de Incidentes Regulatorios para el Switch CCE del Banco Central de Reserva del Perú (Circular BCRP N.° 0014-2023). |

### `pe.gob.bcrp.sigir.domain.entity`

Entidades JPA del dominio de SIGIR: incidentes, entidades financieras, categorías normativas, historial de estados (bitácora append-only) y reportes regulatorios SFT para el BCRP.

| Tipo | Clase | Públicos | Descripción |
| :--- | :--- | :---: | :--- |
| class | `CategoriaIncidente` | 19 | Entidad JPA que representa una categoría normativa de incidente, tal como la define la Circular BCRP N.° 0014-2023 para el Switch CCE. |
| class | `EntidadFinanciera` | 32 | Entidad JPA que representa una entidad financiera participante del ecosistema de pagos interoperables (por ejemplo, billeteras digitales y bancos conectados al Switch CCE). |
| class | `HistorialEstado` | 26 | Entidad JPA que representa una transición de estado de un `Incidente`. |
| class | `Incidente` | 54 | Entidad JPA central del sistema: representa un incidente regulatorio de una entidad financiera sobre el Switch CCE (Circular BCRP N.° 0014-2023). |
| class | `ReporteBCRP` | 32 | Entidad JPA que representa un reporte regulatorio (SFT) generado para el BCRP. |

### `pe.gob.bcrp.sigir.domain.enums`

Enumeraciones del dominio de SIGIR: estados del ciclo de vida del incidente, origen de detección y severidad.

| Tipo | Clase | Públicos | Descripción |
| :--- | :--- | :---: | :--- |
| enum | `EstadoIncidente` | 1 | Representa los estados finitos del ciclo de vida de un incidente regulatorio según la máquina de estados aprobada en la normativa BCRP. |
| enum | `OrigenDeteccion` | 1 | Canal u origen mediante el cual se identificó y capturó el incidente. |
| enum | `Severidad` | 2 | Grado de severidad e impacto del incidente sobre el sistema nacional de pagos. |

### `pe.gob.bcrp.sigir.monitoring`

Observabilidad del sistema SIGIR.

| Tipo | Clase | Públicos | Descripción |
| :--- | :--- | :---: | :--- |
| class | `CceSwitchHealthIndicator` | 2 | Indicador de salud operativo personalizado para el Switch Interbancario CCE y entidades reguladas. |
| class | `CorrelationIdFilter` | 3 | Filtro de observabilidad que asigna un Correlation-ID único (MDC traceId) a cada solicitud HTTP para trazabilidad forense unificada en logs estructurados y respuestas API. |
| class | `SigirMetricsService` | 8 | Servicio centralizado de métricas de negocio y rendimiento (Micrometer / Prometheus) alineado a los indicadores regulatorios de la Circular BCRP N° 0014-2023. |

### `pe.gob.bcrp.sigir.repository`

Repositorios Spring Data JPA de SIGIR para el acceso a las entidades de `pe.gob.bcrp.sigir.domain.entity`.

| Tipo | Clase | Públicos | Descripción |
| :--- | :--- | :---: | :--- |
| interface | `CategoriaIncidenteRepository` | 0 | Repositorio Spring Data JPA de `pe.gob.bcrp.sigir.domain.entity.CategoriaIncidente` (tabla `categorias_incidentes`). |
| interface | `EntidadFinancieraRepository` | 0 | Repositorio Spring Data JPA de `pe.gob.bcrp.sigir.domain.entity.EntidadFinanciera` (tabla `entidades_financieras`). |
| interface | `HistorialEstadoRepository` | 0 | Repositorio Spring Data JPA de `pe.gob.bcrp.sigir.domain.entity.HistorialEstado` (tabla `historial_estados`), bitácora de transiciones de estado de los incidentes. |
| interface | `IncidenteRepository` | 0 | Repositorio Spring Data JPA de `pe.gob.bcrp.sigir.domain.entity.Incidente` (tabla `incidentes`). |
| interface | `ReporteBCRPRepository` | 0 | Repositorio Spring Data JPA de `pe.gob.bcrp.sigir.domain.entity.ReporteBCRP` (tabla `reportes_regulatorios_bcrp`). |

### `pe.gob.bcrp.sigir.security`

Configuración de seguridad de SIGIR.

| Tipo | Clase | Públicos | Descripción |
| :--- | :--- | :---: | :--- |
| class | `ProblemDetailSecurityHandler` | 3 | Traduce los rechazos de Spring Security a respuestas RFC 7807 (`ProblemDetail`), con los mismos metadatos normativos que `pe.gob.bcrp.sigir.web.exception.GlobalExceptionHandler`. |
| class | `SecurityConfig` | 5 | Configuración de seguridad de la API: autenticación HTTP Basic sin estado (sin sesión ni CSRF), CORS, autorización por rol y usuarios de respaldo para entorno local. |

### `pe.gob.bcrp.sigir.service`

Capa de servicios de aplicación de SIGIR.

| Tipo | Clase | Públicos | Descripción |
| :--- | :--- | :---: | :--- |
| class | `EntidadFinancieraService` | 7 | Servicio de aplicación para la gestión del catálogo de entidades financieras supervisadas por el BCRP y para el cálculo de su estado de salud operativo. |
| interface | `IIncidenteService` | 0 | Puerto de Entrada (Inbound Port) para la Gestión del Ciclo de Vida de Incidentes. |
| class | `IncidenteService` | 10 | Implementación del ciclo de vida de incidentes regulatorios del Switch CCE. |
| class | `ReporteAnaliticoService` | 3 | Servicio analitico del Modulo de Reportes Clave (APF2). |
| class | `SftReportService` | 6 | Servicio que compila el reporte normativo SFT dirigido al BCRP. |

### `pe.gob.bcrp.sigir.web.controller`

Controladores REST de SIGIR - BCRP bajo el prefijo `/api/v1`.

| Tipo | Clase | Públicos | Descripción |
| :--- | :--- | :---: | :--- |
| class | `EntidadFinancieraController` | 5 | Controlador REST del catálogo de entidades financieras (bancos, billeteras y switches). |
| class | `IncidenteController` | 7 | Controlador REST de gestión de incidentes y su máquina de estados. |
| class | `ReporteBCRPController` | 6 | Controlador REST de reportes regulatorios para el BCRP y de analítica de disponibilidad. |

### `pe.gob.bcrp.sigir.web.dto`

Objetos de transferencia de datos (DTO) de la capa web de SIGIR - BCRP.

| Tipo | Clase | Públicos | Descripción |
| :--- | :--- | :---: | :--- |
| class | `CambioEstadoDTO` | 13 | DTO de entrada para solicitar la transición de estado de un incidente en su ciclo de vida normativo. |
| class | `EntidadSaludDTO` | 28 | DTO de salida con el estado de salud (semáforo de telemetría) de una entidad financiera. |
| class | `IncidenteRegistroDTO` | 25 | DTO de entrada para el registro manual de un incidente. |
| class | `IncidenteResponseDTO` | 58 | DTO de salida con la representación completa de un incidente. |
| class | `IndisponibilidadDTO` | 19 | DTO de salida con las métricas de indisponibilidad de una entidad financiera (RF-09). |
| class | `KpiDashboardDTO` | 14 | DTO de salida del dashboard global de KPIs (RF-09). |

### `pe.gob.bcrp.sigir.web.exception`

Manejo global de excepciones de la API REST de SIGIR - BCRP.

| Tipo | Clase | Públicos | Descripción |
| :--- | :--- | :---: | :--- |
| class | `GlobalExceptionHandler` | 6 | Manejador global de excepciones estandarizado bajo RFC 7807 (ProblemDetail de Spring Boot 3). |

### `pe.gob.bcrp.sigir.worker`

Procesos en segundo plano de SIGIR.

| Tipo | Clase | Públicos | Descripción |
| :--- | :--- | :---: | :--- |
| class | `TelemetriaWorker` | 5 | Worker de telemetría que sondea periódicamente la URL de healthcheck de cada entidad financiera activa y registra automáticamente un incidente cuando detecta una falla. |

---
*Resumen generado a partir de los comentarios Javadoc del código fuente (2026-12-08).*
