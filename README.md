# SIGIR-BCRP

**Proyecto Final · Semana 18**

El Sistema Integral de Gestión de Incidentes Regulatorios para Pagos Digitales es un prototipo académico. La consola reúne registros de salud, incidentes y reportes de ejemplo para ensayar cómo un equipo de operaciones detecta, atiende y documenta una interrupción. Las pruebas usan datos de ejercicio y servicios aislados.

## Entrega final

| Archivo | Uso |
| --- | --- |
| [Informe final en PDF](01_DOCUMENTACION_TECNICA/SIGIR_BCRP_Informe_Final_Semana_18.pdf) | Entrega académica con resultados y anexos |
| [Informe final en Word](01_DOCUMENTACION_TECNICA/SIGIR_BCRP_Informe_Final_Semana_18.docx) | Versión editable |
| [Presentación final en PowerPoint](01_DOCUMENTACION_TECNICA/SIGIR_BCRP_Presentacion_Final_Semana_18.pptx) | Sustentación |
| [Guion de sustentación](01_DOCUMENTACION_TECNICA/SIGIR_BCRP_Guion_Sustentacion_Semana_18.md) | Turnos, tiempos y recorrido de demostración |
| [Evidencia por criterio](01_DOCUMENTACION_TECNICA/EVIDENCIAS_PROYECTO_FINAL.md) | Resultados fechados, fuentes y límites del ensayo |
| [Javadoc HTML](01_DOCUMENTACION_TECNICA/anexos/SIGIR_BCRP_Javadoc_Semana_18.zip) | Referencia de código. Extraer y abrir `apidocs/index.html` |

## Equipo

Curso Integrador I: Sistemas Software, sección 57524. Universidad Tecnológica del Perú, diciembre de 2026.

- Frank Emiliano Vargas Huamán
- Fernando Alber Alfredo Romero Requejo
- Joel Leonardo Olaya Vivas

Docente: Ing. Yony Zamata Condori.

## Cómo funciona

La consola web consume una API REST con Spring Boot 3.3.3 y Java 17. Los controladores reciben las solicitudes, los servicios aplican las reglas de negocio y los repositorios Spring Data JPA acceden a PostgreSQL 15. PostgreSQL registra el historial de cambios de estado y un disparador restringe su modificación. El exportador genera un reporte de demostración y calcula un resumen SHA-256 de su contenido.

La autenticación usa cuentas en PostgreSQL, sesiones de servidor y protección CSRF. En la pantalla de acceso, cualquier persona puede solicitar una cuenta. Un administrador verifica la identidad, elige el rol y aprueba o rechaza la solicitud desde **Usuarios**. La bitácora registra autenticaciones, decisiones de alta y cambios de negocio originados por la API. [Guía de cuentas y despliegue](05_DESPLIEGUE_Y_SCRIPTS/README.md#autenticación-local-primer-administrador-y-cuentas)

```mermaid
flowchart LR
    UI["Consola web"] --> Nginx
    Nginx --> REST["Controladores REST"]
    Worker["Worker de telemetría"] --> Service["Servicios de negocio"]
    REST --> Service
    Service --> JPA["Repositorios Spring Data JPA"]
    JPA --> DB[("PostgreSQL 15")]
    Actuator["Spring Boot Actuator"] --> Prometheus
```

La Circular 0024-2022-BCRP da contexto al caso de interoperabilidad. Las circulares 0009-2024-BCRP y 0005-2025-BCRP describen requisitos de calidad aplicables a entidades reguladas. El informe documenta el alcance del prototipo y el origen de sus indicadores. [Reglamento de interoperabilidad](https://www.bcrp.gob.pe/docs/Transparencia/Normas-Legales/Circulares/2022/circular-0024-2022-bcrp.pdf) · [Reglamento de calidad](https://www.bcrp.gob.pe/docs/Transparencia/Normas-Legales/Circulares/2024/circular-0009-2024-bcrp.pdf) · [Modificación de 2025](https://www.bcrp.gob.pe/docs/Transparencia/Normas-Legales/Circulares/2025/circular-0005-2025-bcrp.pdf)

## Ejecutar y verificar

1. Sigue la [guía de despliegue local con Maven y Docker Compose](05_DESPLIEGUE_Y_SCRIPTS/README.md).
2. Consulta el [plan de monitoreo](01_DOCUMENTACION_TECNICA/PLAN_MONITOREO_Y_OBSERVABILIDAD.md) para verificar salud, logs y métricas.
3. Sigue el [plan de mantenimiento y recuperación](01_DOCUMENTACION_TECNICA/PLAN_MANTENIMIENTO_Y_BACKUPS.md) para ensayar la restauración en una base aislada.

El 11 de diciembre de 2026, el backend de la versión `e8d3c21` pasó 24 pruebas con Maven y JDK 17. El ensayo de recuperación ejecutó los scripts del repositorio con PostgreSQL 15 y comprobó paridad entre la base de origen y una base nueva. La [matriz de evidencia](01_DOCUMENTACION_TECNICA/EVIDENCIAS_PROYECTO_FINAL.md) registra el resultado de cada verificación y distingue la evidencia de esta versión de la del [PR #12](https://github.com/frankitoromas-tech/sigir-bcrp/pull/12).

## Repositorio

| Directorio | Contenido |
| --- | --- |
| [01_DOCUMENTACION_TECNICA](01_DOCUMENTACION_TECNICA/README.md) | Entrega final, anexos y materiales de avances previos |
| [02_BASE_DE_DATOS](02_BASE_DE_DATOS/README.md) | Esquema, datos iniciales y diccionario |
| [03_BACKEND_SPRINGBOOT](03_BACKEND_SPRINGBOOT/README.md) | API, lógica de negocio y pruebas |
| [04_FRONTEND_UI](04_FRONTEND_UI/README.md) | Consola web y recorrido de demostración |
| [05_DESPLIEGUE_Y_SCRIPTS](05_DESPLIEGUE_Y_SCRIPTS/README.md) | Docker Compose, Nginx, Prometheus, respaldos y cron |
