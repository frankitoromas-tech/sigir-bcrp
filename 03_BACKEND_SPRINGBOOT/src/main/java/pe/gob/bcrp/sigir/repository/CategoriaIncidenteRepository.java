package pe.gob.bcrp.sigir.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pe.gob.bcrp.sigir.domain.entity.CategoriaIncidente;

import java.util.Optional;

/**
 * Repositorio Spring Data JPA de {@link pe.gob.bcrp.sigir.domain.entity.CategoriaIncidente}
 * (tabla {@code categorias_incidentes}).
 */
@Repository
public interface CategoriaIncidenteRepository extends JpaRepository<CategoriaIncidente, Long> {
    /**
     * Busca una categoría por su código normativo.
     *
     * @param codigoNormativo código normativo único de la categoría
     * @return la categoría encontrada, o vacío si no existe
     */
    Optional<CategoriaIncidente> findByCodigoNormativo(String codigoNormativo);
}
