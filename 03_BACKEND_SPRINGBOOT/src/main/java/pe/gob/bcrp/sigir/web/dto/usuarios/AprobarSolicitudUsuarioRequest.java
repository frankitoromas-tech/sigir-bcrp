package pe.gob.bcrp.sigir.web.dto.usuarios;

import jakarta.validation.constraints.NotNull;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;

public record AprobarSolicitudUsuarioRequest(@NotNull RolUsuario rol) {
}
