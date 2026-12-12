# Backend de SIGIR-BCRP

Java 17, Spring Boot 3.3.3, Spring Data JPA y PostgreSQL 15. El perfil `local` utiliza H2 para ensayos rápidos.

| Paquete | Responsabilidad |
| --- | --- |
| `web.controller`, `web.dto` | Endpoints REST y representación de solicitudes y respuestas |
| `service` | Alta y cambios de estado de incidentes, indicadores y exportación del reporte |
| `domain`, `repository` | Entidades, enumeraciones y acceso a datos con JPA |
| `worker` | Sondeo programado de endpoints configurados |
| `security` | Autenticación y control de acceso por rol |
| `monitoring` | Salud, métricas y correlación de solicitudes |

## Compilar y probar

Desde esta carpeta, con JDK 17 y Maven:

```bash
mvn -B clean package
```

La ejecución del 11 de diciembre de 2026, sobre la base `e8d3c21`, registró 24 pruebas de JUnit 5 con Surefire, sin fallos, errores ni omisiones. Los reportes de cada ejecución aparecen en `target/surefire-reports/`. Consulta la [matriz de evidencias](../01_DOCUMENTACION_TECNICA/EVIDENCIAS_PROYECTO_FINAL.md) para los resultados por rama.

## Consultar la API

| Recurso | Operaciones |
| --- | --- |
| `/api/v1/auth` | Sesión de servidor, CSRF, cambio de contraseña y recepción de solicitudes |
| `/api/v1/admin/users` | Cuentas y decisiones sobre solicitudes para ADMIN |
| `/api/v1/auditoria` | Eventos paginados para ADMIN y AUDITOR |
| `/api/v1/entidades` | Catálogo y consulta de salud |
| `/api/v1/incidentes` | Listado, registro, transición de estado y trazabilidad |
| `/api/v1/reportes` | Indicadores, indisponibilidad y generación o descarga de reportes de ejemplo |
| `/actuator/health`, `/actuator/prometheus` | Estado de componentes y exportación de métricas |

Sigue la [guía de despliegue](../05_DESPLIEGUE_Y_SCRIPTS/README.md) para levantar el entorno con PostgreSQL y Nginx. El [Javadoc de Semana 18](../01_DOCUMENTACION_TECNICA/anexos/SIGIR_BCRP_Javadoc_Semana_18.zip) contiene la referencia de clases y métodos.

El 12 de diciembre de 2026 se ejecutaron 82 pruebas sin fallos, errores ni omisiones. La suite verificó las migraciones en H2 y PostgreSQL 15 con Testcontainers y el flujo de solicitud, aprobación, rechazo y auditoría. [Matriz de evidencias](../01_DOCUMENTACION_TECNICA/EVIDENCIAS_PROYECTO_FINAL.md)
