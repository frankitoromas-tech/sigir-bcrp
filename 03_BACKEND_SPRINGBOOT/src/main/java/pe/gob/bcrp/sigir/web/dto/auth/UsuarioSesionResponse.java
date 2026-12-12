package pe.gob.bcrp.sigir.web.dto.auth;

import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;

public record UsuarioSesionResponse(
        Long id, String email, String nombre, RolUsuario rol, boolean debeCambiarPassword) {

    public static UsuarioSesionResponse desde(UsuarioApp usuario) {
        return new UsuarioSesionResponse(
                usuario.getId(),
                usuario.getEmail(),
                usuario.getNombre(),
                usuario.getRol(),
                usuario.isDebeCambiarPassword());
    }
}
