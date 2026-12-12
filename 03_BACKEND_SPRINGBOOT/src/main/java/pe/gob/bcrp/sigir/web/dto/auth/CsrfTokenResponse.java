package pe.gob.bcrp.sigir.web.dto.auth;

public record CsrfTokenResponse(String token, String headerName) {
}
