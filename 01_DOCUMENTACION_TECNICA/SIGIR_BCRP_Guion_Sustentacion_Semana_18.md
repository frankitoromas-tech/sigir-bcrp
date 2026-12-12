# Guion de sustentación de SIGIR-BCRP

Proyecto Final, Semana 18. Curso Integrador I, Sistemas Software, sección 57524.

Los tres integrantes exponen durante **9 minutos y 25 segundos**. Los **35 segundos** restantes se reservan para transiciones y pequeños retrasos. Ensayen juntos con cronómetro antes de sustentar.

| Integrante | Tiempo | Láminas | Tema |
| --- | --- | --- | --- |
| Fernando Alber Alfredo Romero Requejo | 00:00 a 02:10 | 1 a 3 | Problema, alternativas y diseño |
| Frank Emiliano Vargas Huamán | 02:10 a 05:35 | 4 a 6 | Despliegue, monitoreo y recuperación |
| Joel Leonardo Olaya Vivas | 05:35 a 09:25 | 7 a 10 | Pruebas, demostración y cierre |

## Antes de exponer

- Abre el PowerPoint, el [informe final](SIGIR_BCRP_Informe_Final_Semana_18.pdf) y la consola de ensayo. Comprueba que la presentación conserva el formato 16:9 y que la vista del presentador muestra las notas.
- Deja abierta una sesión de ensayo con permisos de operador y un ticket sintético. Ten disponible un ticket de muestra con historial y la pantalla de reportes. Oculta credenciales y datos de conexión.
- Usa el cronómetro de la exposición. A las 02:10 y las 05:35, el siguiente integrante toma la palabra. Reserva hasta 1:20 para la demostración, incluido el retorno a las diapositivas.
- A los 20 segundos de una demora en la consola, pasa al recorrido alternativo descrito al final de esta guía.

## Guion por lámina

### 1. SIGIR-BCRP

**Fernando Alber Alfredo Romero Requejo / 00:00 a 00:32**

Buenos días, ingeniero Yony Zamata Condori. Somos Fernando Romero, Frank Vargas y Joel Olaya. Presentamos SIGIR-BCRP, un prototipo académico para seguir incidentes en servicios de pago interoperables. La pregunta del proyecto es cómo pasar de una alerta dispersa a un incidente que un operador pueda seguir y comprobar. Veremos el diseño, el entorno de ensayo y la evidencia que respalda el alcance presentado.

### 2. Del aviso disperso al incidente trazable

**Fernando Alber Alfredo Romero Requejo / 00:32 a 01:30**

El problema aparece cuando el aviso, la atención y el reporte quedan en registros distintos. Sin un identificador común, cuesta reconstruir quién atendió el incidente y qué ocurrió en cada paso. Comparamos un monolito MVC, una consola con API separada y un diseño de servicios distribuidos. Elegimos la segunda alternativa porque mantenía separadas la interfaz y las reglas de negocio dentro de un despliegue manejable para el equipo. La interoperabilidad y los requisitos de calidad dan contexto al proyecto. La demostración se desarrolla con datos de ensayo y cubre sondeo, registro, cambios de estado, historial y reporte.

### 3. Arquitectura por capas

**Fernando Alber Alfredo Romero Requejo / 01:30 a 02:10**

La consola se ocupa de la vista. Los controladores traducen solicitudes y respuestas con DTO. La lógica de estados y transacciones pasa por los servicios y el acceso a datos por repositorios Spring Data. Aplicamos MVC en la capa web y DAO en repositorios. El principio SOLID de responsabilidad única guía la división. La interfaz IIncidenteService define el contrato del servicio. El sondeo es otro punto de entrada. Frank explicará cómo se levanta y se opera este conjunto.

### 4. Despliegue con Maven y Docker Compose

**Frank Emiliano Vargas Huamán / 02:10 a 03:13**

Para reproducir la instalación, Maven compila el backend y genera el JAR de Spring Boot. Docker Compose reúne cinco servicios. Nginx sirve la consola y reenvía las peticiones de la API al backend. PostgreSQL conserva el esquema y los datos en un volumen, mientras Prometheus consulta las métricas y el contenedor de cron ejecuta los trabajos de mantenimiento. Durante el arranque, una comprobación de salud permite verificar que la aplicación responda antes de usar la consola. Este despliegue sirve para repetir la validación del equipo sobre una configuración conocida y aislar problemas por componente.

### 5. Salud y rendimiento del servicio

**Frank Emiliano Vargas Huamán / 03:13 a 04:27**

Seguimos tres señales. Actuator dice si los componentes de la aplicación responden. Prometheus recoge sus métricas y evalúa reglas configuradas. Los registros incluyen un identificador de correlación para buscar qué pasó con la misma solicitud. En el ensayo local del cuatro de diciembre enviamos treinta y dos solicitudes a través de Nginx con cuatro clientes concurrentes. Las treinta y dos terminaron correctamente y el percentil noventa y cinco fue de doscientos nueve coma un milisegundos. El resultado describe esa muestra. Para hablar de disponibilidad en producción se necesitaría otro entorno y una ventana de medición representativa.

### 6. Mantenimiento y recuperación de datos

**Frank Emiliano Vargas Huamán / 04:27 a 05:35**

Cron comprueba la salud cada cinco minutos. El respaldo está programado diariamente y el mantenimiento de la base se ejecuta los domingos. El archivo de PostgreSQL se guarda comprimido con un SHA doscientos cincuenta y seis que ayuda a detectar alteraciones durante el almacenamiento. El once de diciembre restauramos el respaldo en una base aislada de PostgreSQL 15. Verificamos el archivo y comprobamos que los conteos de las seis tablas coincidían con los de origen. También comprobamos que el disparador de auditoría seguía activo. Con esto enlazamos la operación con la evidencia del proyecto. Joel mostrará qué se verificó en las pruebas y cómo se ve el recorrido del incidente.

### 7. Pruebas de software y seguridad

**Joel Leonardo Olaya Vivas / 05:35 a 06:42**

La cifra de la izquierda corresponde al resultado de JUnit y Surefire sobre la versión base del proyecto. Estas pruebas verifican reglas de incidentes, servicios y comportamiento del backend. Para seguridad, el código separa los roles de operador, supervisor y administrador. Las comprobaciones adicionales de autorización, cobertura, dependencias y navegador están documentadas en el pull request doce. Ese resultado pertenece a la rama de QA. Cada resultado identifica su revisión de código y el entorno de prueba.

### 8. Demostración de un incidente de prueba

**Joel Leonardo Olaya Vivas / 06:42 a 08:02**

En la consola de ensayo vemos el registro de incidentes. Abrimos un ticket de ejemplo, identificamos su código y comprobamos el estado actual. Tras un cambio autorizado, volvemos al mismo ticket y consultamos su historial. Esta es la evidencia que conecta la atención con su registro. La pantalla de reportes permite revisar la salida de prueba. En el documento de entrega está la secuencia con sus evidencias para presentar el mismo caso si el navegador no responde.

### 9. Alcance y evidencia de la entrega

**Joel Leonardo Olaya Vivas / 08:02 a 08:55**

La consigna ordenó el desarrollo en cinco hitos. Para las pruebas tenemos resultados de la suite, para seguridad tenemos los controles y su evidencia por rama, para el despliegue el empaquetado y los servicios, para monitoreo los datos del ensayo y para mantenimiento el plan y sus verificaciones. Los porcentajes de la izquierda son hitos de la consigna. La matriz del informe identifica la evidencia de cada capacidad y el alcance de lo demostrado.

### 10. Resultado y alcance demostrado

**Joel Leonardo Olaya Vivas / 08:55 a 09:25**

El aporte de SIGIR es poder seguir un incidente de principio a fin, con un identificador que une el registro, los cambios de estado y la consulta de su historial. Además comprobamos que una copia de PostgreSQL se pudo recuperar en una base aislada. Gracias por su atención. Quedamos atentos a sus preguntas.

## Demostración de respaldo

1. Conserva la lámina 8 a la vista. Describe cómo se abre un ticket de ensayo y cómo su código permite seguirlo cuando cambia el estado.
2. Abre los anexos del informe y señala la evidencia disponible del registro, el historial o la salida de reporte. Identifica la fecha, la versión y el escenario correspondientes.
3. Si la proyección solo muestra el PowerPoint, recorre los tres pasos del diagrama e indica qué evidencia se consultaría. Continúa con la lámina 9 al minuto 08:02.

## Preguntas del jurado

- **¿Por qué consola y API separadas?** Permite cambiar la vista con un contrato HTTP estable. El backend conserva la validación y las reglas de negocio, y los repositorios encapsulan el acceso a datos.
- **¿Qué demuestra el p95 de 209,1 ms?** Resume la latencia de 32 solicitudes realizadas contra Nginx en un ensayo local con cuatro clientes concurrentes. Se reporta con su fecha y alcance.
- **¿Qué comprueba SHA-256?** Permite verificar la integridad de los datos incluidos en el cálculo. Para recuperar un respaldo también se debe restaurar en un entorno separado y comprobar el contenido.
- **¿Para qué sirve el estado de Actuator?** Comprueba la salud de la aplicación y sus componentes. El indicador `cceSwitch` trabaja con el catálogo y los incidentes del prototipo.
- **¿Qué evidencia de calidad pertenece a la versión base?** El resultado de JUnit y Surefire presentado corresponde a e8d3c21. La cobertura y la verificación ampliada de seguridad se atribuyen al [PR #12](https://github.com/frankitoromas-tech/sigir-bcrp/pull/12).
- **¿Qué norma sustenta el contexto de pagos?** El marco de interoperabilidad proviene de la Circular 0024-2022-BCRP. La Circular 0009-2024-BCRP y su modificación 0005-2025-BCRP dan el contexto de niveles de calidad.

## Material de exposición

- [Presentación final](SIGIR_BCRP_Presentacion_Final_Semana_18.pptx)
- [Informe final](SIGIR_BCRP_Informe_Final_Semana_18.pdf)
- [Repositorio de SIGIR-BCRP](https://github.com/frankitoromas-tech/sigir-bcrp)
