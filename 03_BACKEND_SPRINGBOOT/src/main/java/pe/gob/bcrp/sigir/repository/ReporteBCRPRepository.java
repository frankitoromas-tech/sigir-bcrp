package pe.gob.bcrp.sigir.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pe.gob.bcrp.sigir.domain.entity.ReporteBCRP;

import java.util.Optional;

/**
 * Repositorio Spring Data JPA de {@link pe.gob.bcrp.sigir.domain.entity.ReporteBCRP}
 * (tabla {@code reportes_regulatorios_bcrp}).
 */
@Repository
public interface ReporteBCRPRepository extends JpaRepository<ReporteBCRP, Long> {
    /**
     * Busca un reporte regulatorio por su número de envío.
     *
     * @param numeroEnvio número de envío único del reporte
     * @return el reporte encontrado, o vacío si no existe
     */
    Optional<ReporteBCRP> findByNumeroEnvio(String numeroEnvio);
}
