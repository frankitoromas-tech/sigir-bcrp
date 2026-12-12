package pe.gob.bcrp.sigir.web.dto.usuarios;

import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;

import java.time.Instant;

public record UsuarioResumenResponse(
        Long id,
        String email,
        String nombre,
        RolUsuario rol,
        boolean activo,
        boolean debeCambiarPassword,
        Instant creadoEn) {

    public static UsuarioResumenResponse desde(UsuarioApp usuario) {
        return new UsuarioResumenResponse(
                usuario.getId(),
                usuario.getEmail(),
                usuario.getNombre(),
                usuario.getRol(),
                usuario.isActivo(),
                usuario.isDebeCambiarPassword(),
                usuario.getCreadoEn());
    }
}
