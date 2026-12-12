package pe.gob.bcrp.sigir.web.dto.usuarios;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;

public record CrearUsuarioRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 120) String nombre,
        @NotNull RolUsuario rol) {
}
