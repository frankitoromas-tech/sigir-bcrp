package pe.gob.bcrp.sigir.web.dto.usuarios;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;

import java.nio.charset.StandardCharsets;

public record RegistrarSolicitudUsuarioRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 120) String nombre,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank @Size(min = 12, max = 72) String password) {

    public RegistrarSolicitudUsuarioRequest {
        email = UsuarioApp.normalizarEmail(email);
        nombre = nombre == null ? null : nombre.trim();
    }

    @JsonIgnore
    @AssertTrue(message = "La contraseña admite como máximo 72 bytes en UTF-8.")
    public boolean isPasswordValidoEnBcrypt() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Override
    public String toString() {
        return "RegistrarSolicitudUsuarioRequest";
    }
}
