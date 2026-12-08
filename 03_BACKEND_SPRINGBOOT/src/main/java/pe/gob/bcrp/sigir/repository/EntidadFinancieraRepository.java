package pe.gob.bcrp.sigir.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pe.gob.bcrp.sigir.domain.entity.EntidadFinanciera;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data JPA de {@link pe.gob.bcrp.sigir.domain.entity.EntidadFinanciera}
 * (tabla {@code entidades_financieras}).
 */
@Repository
public interface EntidadFinancieraRepository extends JpaRepository<EntidadFinanciera, Long> {
    /**
     * Lista las entidades financieras activas.
     *
     * @return entidades con {@code activo = true}; lista vacía si no hay ninguna
     */
    List<EntidadFinanciera> findByActivoTrue();
    /**
     * Busca una entidad financiera por su código BCRP.
     *
     * @param codigoBcrp código BCRP único de la entidad
     * @return la entidad encontrada, o vacío si no existe
     */
    Optional<EntidadFinanciera> findByCodigoBcrp(String codigoBcrp);
    /**
     * Indica si existe una entidad financiera con el código BCRP dado.
     *
     * @param codigoBcrp código BCRP a verificar
     * @return {@code true} si existe una entidad con ese código; {@code false} en caso contrario
     */
    boolean existsByCodigoBcrp(String codigoBcrp);
}
