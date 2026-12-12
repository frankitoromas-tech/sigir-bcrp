package pe.gob.bcrp.sigir.web.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.gob.bcrp.sigir.service.UsuarioCuentaService;
import pe.gob.bcrp.sigir.web.dto.usuarios.CrearUsuarioRequest;
import pe.gob.bcrp.sigir.web.dto.usuarios.UsuarioCreadoResponse;
import pe.gob.bcrp.sigir.web.dto.usuarios.UsuarioResumenResponse;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/users")
public class UsuarioAdminController {

    private final UsuarioCuentaService usuarioCuentaService;

    public UsuarioAdminController(UsuarioCuentaService usuarioCuentaService) {
        this.usuarioCuentaService = usuarioCuentaService;
    }

    @GetMapping
    public List<UsuarioResumenResponse> listar() {
        return usuarioCuentaService.listarUsuarios();
    }

    @PostMapping
    public ResponseEntity<?> crear(
            @Valid @RequestBody CrearUsuarioRequest request,
            @AuthenticationPrincipal UserDetails actor) {
        try {
            String actorRole = actor.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .filter(authority -> authority.startsWith("ROLE_"))
                    .map(authority -> authority.substring("ROLE_".length()))
                    .findFirst()
                    .orElse(null);
            UsuarioCreadoResponse response = usuarioCuentaService.crearUsuario(
                    request, actor.getUsername(), actorRole);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (UsuarioCuentaService.CorreoDuplicadoException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "An account with that email already exists."));
        }
    }
}
