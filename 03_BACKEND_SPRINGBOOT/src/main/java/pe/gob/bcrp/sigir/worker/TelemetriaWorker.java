package pe.gob.bcrp.sigir.worker;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import pe.gob.bcrp.sigir.domain.entity.EntidadFinanciera;
import pe.gob.bcrp.sigir.monitoring.SigirMetricsService;
import pe.gob.bcrp.sigir.repository.EntidadFinancieraRepository;
import pe.gob.bcrp.sigir.service.IIncidenteService;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Worker de telemetría que sondea periódicamente la URL de healthcheck de cada entidad financiera
 * activa y registra automáticamente un incidente cuando detecta una falla.
 *
 * Se ejecuta cada 30 segundos por defecto (propiedad {@code sigir.telemetria.intervalo-milisegundos})
 * y se habilita con {@code sigir.telemetria.habilitada} (activo si la propiedad no existe). Los
 * sondeos se ejecutan en paralelo en un pool de 8 hilos daemon.
 */
@Component
@ConditionalOnProperty(prefix = "sigir.telemetria", name = "habilitada", havingValue = "true", matchIfMissing = true)
public class TelemetriaWorker {

    private static final Logger log = LoggerFactory.getLogger(TelemetriaWorker.class);

    private final EntidadFinancieraRepository entidadRepository;
    private final IIncidenteService incidenteService;
    private final RestTemplate restTemplate;
    private final ExecutorService executor;
    private SigirMetricsService metricsService;

    /**
     * Inyecta el servicio de métricas. Es opcional: si no está disponible no se registra la duración
     * de los sondeos.
     *
     * @param metricsService servicio de métricas Micrometer
     */
    @Autowired(required = false)
    public void setMetricsService(SigirMetricsService metricsService) {
        this.metricsService = metricsService;
    }

    /**
     * Crea el worker e inicializa el pool de hilos de sondeo (8 hilos daemon).
     *
     * @param entidadRepository repositorio de entidades financieras
     * @param incidenteService  servicio de incidentes usado para registrar fallas
     * @param restTemplate      cliente HTTP con el que se sondea cada entidad
     */
    public TelemetriaWorker(EntidadFinancieraRepository entidadRepository,
                            IIncidenteService incidenteService,
                            RestTemplate restTemplate) {
        this.entidadRepository = entidadRepository;
        this.incidenteService = incidenteService;
        this.restTemplate = restTemplate;
        this.executor = Executors.newFixedThreadPool(8, r -> {
            Thread t = new Thread(r);
            t.setName("sigir-telemetria-worker-" + t.getId());
            t.setDaemon(true);
            return t;
        });
    }

    /**
     * Ejecuta un ciclo de sondeo: toma las entidades activas con URL de healthcheck informada y las
     * sondea en paralelo. Espera como máximo 10 segundos a que terminen todas las tareas; si hay
     * timeout o error parcial lo registra como advertencia y no propaga la excepción. Se programa con
     * {@code fixedDelay}, de modo que el siguiente ciclo inicia tras terminar el anterior.
     */
    @Scheduled(fixedDelayString = "${sigir.telemetria.intervalo-milisegundos:30000}")
    public void ejecutarCicloSondeoTelemetria() {
        List<EntidadFinanciera> activas = entidadRepository.findByActivoTrue();
        log.debug("Iniciando sondeo paralelo de salud sobre {} entidades financieras...", activas.size());

        List<CompletableFuture<Void>> tareas = activas.stream()
                .filter(entidad -> entidad.getUrlHealthcheck() != null && !entidad.getUrlHealthcheck().trim().isEmpty())
                .map(entidad -> CompletableFuture.runAsync(() -> sondeoIndividual(entidad), executor))
                .toList();

        try {
            CompletableFuture.allOf(tareas.toArray(new CompletableFuture[0]))
                    .get(10, TimeUnit.SECONDS);
        } catch (Exception ex) {
            log.warn("El ciclo de sondeo paralelo finalizó con timeouts o excepciones parciales: {}", ex.getMessage());
        }
    }

    /**
     * Sondea una entidad con una petición GET. Una respuesta 5xx, un error de conexión o timeout, o
     * cualquier otra excepción se tratan como falla. Siempre registra la duración del sondeo en las
     * métricas.
     */
    private void sondeoIndividual(EntidadFinanciera entidad) {
        String url = entidad.getUrlHealthcheck();
        long inicioMs = System.currentTimeMillis();
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (response.getStatusCode().is5xxServerError()) {
                procesarFallaDetectada(entidad, "HTTP 5xx Server Error (" + response.getStatusCode().value() + ")", response.getBody());
            } else {
                log.debug("Entidad {} saludable. Status: {}", entidad.getNombreComercial(), response.getStatusCode());
            }
        } catch (ResourceAccessException ex) {
            procesarFallaDetectada(entidad, "Timeout o Conexión Rechazada en API", ex.getMessage());
        } catch (Exception ex) {
            procesarFallaDetectada(entidad, "Excepción de Red Inesperada", ex.getMessage());
        } finally {
            if (metricsService != null) {
                metricsService.registrarDuracionSondeoMs(System.currentTimeMillis() - inicioMs);
            }
        }
    }

    /**
     * Registra la alerta y crea un incidente automático solo si la entidad no tiene ya uno abierto,
     * para evitar duplicados.
     */
    private void procesarFallaDetectada(EntidadFinanciera entidad, String motivo, String traza) {
        log.warn("¡ALERTA BCRP! Falla detectada en entidad: {} [{}] - Motivo: {}",
                entidad.getNombreComercial(), entidad.getCodigoBcrp(), motivo);

        boolean yaExisteIncidenteAbierto = incidenteService.existeIncidenteAbiertoParaEntidad(entidad.getIdEntidad());

        if (!yaExisteIncidenteAbierto) {
            log.info("Creando incidente automático para {} debido a caída de servicio.", entidad.getNombreComercial());
            incidenteService.registrarIncidenteAutomatico(entidad, motivo, traza);
        } else {
            log.debug("La entidad {} ya cuenta con un incidente abierto en curso. Omitiendo duplicado.", entidad.getNombreComercial());
        }
    }

    /**
     * Cierra ordenadamente el pool de hilos al destruir el bean: espera hasta 3 segundos y luego fuerza
     * la detención de las tareas pendientes.
     */
    @PreDestroy
    public void shutdown() {
        log.info("Cerrando pool de telemetría de forma ordenada...");
        executor.shutdown();
        try {
            if (!executor.awaitTermination(3, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Configuración que expone el {@link RestTemplate} utilizado por el worker.
     */
    @Configuration
    public static class RestTemplateConfig {
        /**
         * Crea el {@link RestTemplate} con tiempos de conexión y lectura de 3000 ms.
         *
         * @param builder constructor de {@link RestTemplate} provisto por Spring Boot
         * @return el cliente HTTP configurado
         */
        @Bean
        public RestTemplate restTemplate(RestTemplateBuilder builder) {
            return builder
                    .setConnectTimeout(Duration.ofMillis(3000))
                    .setReadTimeout(Duration.ofMillis(3000))
                    .build();
        }
    }
}
