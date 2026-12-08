package pe.gob.bcrp.sigir.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pe.gob.bcrp.sigir.domain.entity.HistorialEstado;

import java.util.List;

/**
 * Repositorio Spring Data JPA de {@link pe.gob.bcrp.sigir.domain.entity.HistorialEstado}
 * (tabla {@code historial_estados}), bitácora de transiciones de estado de los incidentes.
 */
@Repository
public interface HistorialEstadoRepository extends JpaRepository<HistorialEstado, Long> {
    /**
     * Obtiene el historial de transiciones de un incidente ordenado cronológicamente
     * (de la más antigua a la más reciente).
     *
     * @param idIncidente identificador del incidente
     * @return transiciones del incidente ordenadas por {@code fechaTransicion} ascendente
     */
    List<HistorialEstado> findByIncidenteIdIncidenteOrderByFechaTransicionAsc(Long idIncidente);
}
