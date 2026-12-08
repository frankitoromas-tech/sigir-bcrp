package pe.gob.bcrp.sigir;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Clase de arranque de SIGIR - BCRP, Sistema Integral de Gestión de Incidentes Regulatorios para el
 * Switch CCE del Banco Central de Reserva del Perú (Circular BCRP N.° 0014-2023).
 * <p>Habilita la autoconfiguración de Spring Boot y las tareas programadas
 * ({@link EnableScheduling}).</p>
 */
@SpringBootApplication
@EnableScheduling
public class SigirApplication {

    private static final Logger log = LoggerFactory.getLogger(SigirApplication.class);

    /**
     * Punto de entrada de la aplicación: inicia el contexto de Spring Boot y registra en el log
     * un banner informativo con la URL de la documentación OpenAPI (Swagger).
     *
     * @param args argumentos de línea de comandos que se pasan a {@link SpringApplication}
     */
    public static void main(String[] args) {
        SpringApplication.run(SigirApplication.class, args);
        log.info("==========================================================================");
        log.info(" SIGIR - BCRP: Sistema de Gestión de Incidentes Regulatorios Iniciado");
        log.info(" Ecosistema: Pagos Digitales Peruano (Yape, Plim, CCE, Tunki)");
        log.info(" Documentación OpenAPI Swagger: http://localhost:8080/swagger-ui.html");
        log.info("==========================================================================");
    }
}
