package pe.gob.bcrp.sigir.web.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambioPasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 12, max = 256) String newPassword) {
}
