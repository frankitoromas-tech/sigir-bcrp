package pe.gob.bcrp.sigir.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.gob.bcrp.sigir.domain.entity.SolicitudUsuario;

import java.util.List;
import java.util.Optional;

public interface SolicitudUsuarioRepository extends JpaRepository<SolicitudUsuario, Long> {

    boolean existsByEmail(String email);

    List<SolicitudUsuario> findAllByOrderBySolicitadoEnAscIdAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select solicitud from SolicitudUsuario solicitud where solicitud.id = :id")
    Optional<SolicitudUsuario> findByIdForUpdate(@Param("id") Long id);
}
