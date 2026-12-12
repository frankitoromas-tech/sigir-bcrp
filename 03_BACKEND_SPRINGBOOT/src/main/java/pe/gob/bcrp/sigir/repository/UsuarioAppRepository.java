package pe.gob.bcrp.sigir.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;

import java.util.Optional;

public interface UsuarioAppRepository extends JpaRepository<UsuarioApp, Long> {

    Optional<UsuarioApp> findByEmail(String email);

    boolean existsByEmail(String email);
}
