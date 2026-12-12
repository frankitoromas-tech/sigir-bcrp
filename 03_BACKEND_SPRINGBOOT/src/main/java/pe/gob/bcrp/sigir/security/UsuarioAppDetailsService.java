package pe.gob.bcrp.sigir.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.repository.UsuarioAppRepository;

@Service
public class UsuarioAppDetailsService implements UserDetailsService {

    private final UsuarioAppRepository repository;

    public UsuarioAppDetailsService(UsuarioAppRepository repository) {
        this.repository = repository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        UsuarioApp usuario = repository.findByEmail(UsuarioApp.normalizarEmail(email))
                .filter(UsuarioApp::isActivo)
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        return new UsuarioAppUserDetails(usuario);
    }
}
