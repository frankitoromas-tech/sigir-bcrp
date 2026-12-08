package pe.gob.bcrp.sigir.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pe.gob.bcrp.sigir.domain.entity.Incidente;
import pe.gob.bcrp.sigir.domain.enums.EstadoIncidente;
import pe.gob.bcrp.sigir.domain.enums.Severidad;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data JPA de {@link pe.gob.bcrp.sigir.domain.entity.Incidente}
 * (tabla {@code incidentes}). Combina consultas derivadas por nombre y consultas JPQL explícitas.
 */
@Repository
public interface IncidenteRepository extends JpaRepository<Incidente, Long> {

    /**
     * Busca un incidente por su código de ticket.
     *
     * @param codigoTicket código de ticket único del incidente
     * @return el incidente encontrado, o vacío si no existe
     */
    Optional<Incidente> findByCodigoTicket(String codigoTicket);

    /**
     * Lista los incidentes que se encuentran en un estado determinado.
     *
     * @param estadoActual estado a filtrar
     * @return incidentes con ese estado; lista vacía si no hay coincidencias
     */
    List<Incidente> findByEstadoActual(EstadoIncidente estadoActual);

    /**
     * Lista los incidentes de una entidad financiera.
     *
     * @param idEntidad identificador de la entidad financiera
     * @return incidentes de la entidad; lista vacía si no hay coincidencias
     */
    List<Incidente> findByEntidadIdEntidad(Long idEntidad);

    /**
     * Lista los incidentes de una severidad determinada.
     *
     * @param severidad severidad a filtrar
     * @return incidentes con esa severidad; lista vacía si no hay coincidencias
     */
    List<Incidente> findBySeveridad(Severidad severidad);

    /**
     * Lista los incidentes abiertos (estado distinto de {@code CERRADO}) de una entidad.
     *
     * @param idEntidad identificador de la entidad financiera
     * @return incidentes no cerrados de la entidad; lista vacía si no hay ninguno
     */
    @Query("SELECT i FROM Incidente i WHERE i.estadoActual != pe.gob.bcrp.sigir.domain.enums.EstadoIncidente.CERRADO AND i.entidad.idEntidad = :idEntidad")
    List<Incidente> findIncidentesAbiertosPorEntidad(@Param("idEntidad") Long idEntidad);

    /**
     * Indica si una entidad tiene al menos un incidente abierto (estado distinto de {@code CERRADO}).
     *
     * @param idEntidad identificador de la entidad financiera
     * @return {@code true} si existe algún incidente no cerrado para la entidad; {@code false} en caso contrario
     */
    @Query("SELECT COUNT(i) > 0 FROM Incidente i WHERE i.estadoActual != pe.gob.bcrp.sigir.domain.enums.EstadoIncidente.CERRADO AND i.entidad.idEntidad = :idEntidad")
    boolean existeIncidenteAbiertoParaEntidad(@Param("idEntidad") Long idEntidad);

    /**
     * Lista los incidentes en estado {@code CERRADO}, aptos para el reporte normativo,
     * ordenados por fecha y hora de solución descendente.
     *
     * @return incidentes cerrados ordenados por {@code fechaHoraSolucion} descendente
     */
    @Query("SELECT i FROM Incidente i WHERE i.estadoActual = pe.gob.bcrp.sigir.domain.enums.EstadoIncidente.CERRADO ORDER BY i.fechaHoraSolucion DESC")
    List<Incidente> findIncidentesListosParaReporteNormativo();

    /**
     * Lista los incidentes cuya fecha y hora de inicio está dentro del rango dado (ambos extremos incluidos),
     * ordenados por inicio descendente.
     *
     * @param desde inicio del rango (inclusive)
     * @param hasta fin del rango (inclusive)
     * @return incidentes con {@code fechaHoraInicio} en el rango, del más reciente al más antiguo
     */
    @Query("SELECT i FROM Incidente i WHERE i.fechaHoraInicio BETWEEN :desde AND :hasta ORDER BY i.fechaHoraInicio DESC")
    List<Incidente> findPorRangoFechas(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
