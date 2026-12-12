package pe.gob.bcrp.sigir.security;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;
import pe.gob.bcrp.sigir.repository.UsuarioAppRepository;

@Component
public class UsuarioBootstrapRunner implements ApplicationRunner {

    private final UsuarioAppRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public UsuarioBootstrapRunner(
            UsuarioAppRepository repository,
            PasswordEncoder passwordEncoder,
            org.springframework.core.env.Environment environment) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.email = environment.getProperty("SIGIR_BOOTSTRAP_ADMIN_EMAIL", "");
        this.password = environment.getProperty("SIGIR_BOOTSTRAP_ADMIN_PASSWORD", "");
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }
        String normalizedEmail = UsuarioApp.normalizarEmail(email);
        if (normalizedEmail == null || normalizedEmail.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                    "No application users exist. Configure SIGIR_BOOTSTRAP_ADMIN_EMAIL and SIGIR_BOOTSTRAP_ADMIN_PASSWORD.");
        }
        if (!normalizedEmail.contains("@")) {
            throw new IllegalStateException("SIGIR_BOOTSTRAP_ADMIN_EMAIL must be a valid email address.");
        }

        UsuarioApp admin = new UsuarioApp(
                normalizedEmail, "Administrador", passwordEncoder.encode(password), RolUsuario.ADMIN);
        admin.setDebeCambiarPassword(false);
        admin.setActivo(true);
        repository.save(admin);
    }
}
