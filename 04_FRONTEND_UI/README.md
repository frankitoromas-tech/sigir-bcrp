# Consola web de SIGIR-BCRP

La consola presenta el estado de los servicios de pago del entorno académico y permite registrar y seguir incidentes. Para usarla con la API, inicia el [entorno de demostración](../05_DESPLIEGUE_Y_SCRIPTS/README.md) y abre la dirección de Nginx indicada en esa guía.

| Vista | Operación |
| --- | --- |
| `login.html` | Acceso y solicitud de cuenta |
| `usuarios.html` | ADMIN revisa solicitudes y gestiona cuentas |
| `index.html` | Salud de entidades, filtros y registro de incidentes |
| `infraestructura.html` | Topología del caso de estudio |
| `auditoria.html` | Consulta de cambios registrados |
| `reportes.html` | Indicadores y descarga de reportes de ejemplo |

Para la exposición, sigue el [guion de Semana 18](../01_DOCUMENTACION_TECNICA/SIGIR_BCRP_Guion_Sustentacion_Semana_18.md). El recorrido usa datos del entorno de ensayo. Selecciona una entidad de ejemplo, registra un incidente y abre su trazabilidad. El [informe final](../01_DOCUMENTACION_TECNICA/SIGIR_BCRP_Informe_Final_Semana_18.pdf) detalla el alcance y las restricciones del prototipo.

La [evidencia de frontend](QA_VERIFICATION_REPORT.md) registra una corrida anterior de Playwright. Para comparar resultados y revisar qué ramas incluyen pruebas adicionales, consulta la [matriz de la Semana 18](../01_DOCUMENTACION_TECNICA/EVIDENCIAS_PROYECTO_FINAL.md).

Desde **Solicitar cuenta**, completa el formulario y consulta al administrador por el resultado. Un administrador abre **Usuarios**, escoge el rol y aprueba la solicitud o la rechaza. **Crear usuario** sigue disponible para las altas directas. [Guía de cuentas](../05_DESPLIEGUE_Y_SCRIPTS/README.md#autenticación-local-primer-administrador-y-cuentas)
