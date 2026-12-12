package pe.gob.bcrp.sigir.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "solicitudes_usuarios")
public class SolicitudUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "solicitado_en", nullable = false, updatable = false)
    private Instant solicitadoEn;

    protected SolicitudUsuario() {
    }

    public SolicitudUsuario(String email, String nombre, String passwordHash) {
        this.email = UsuarioApp.normalizarEmail(email);
        this.nombre = nombre;
        this.passwordHash = passwordHash;
        this.solicitadoEn = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getNombre() {
        return nombre;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Instant getSolicitadoEn() {
        return solicitadoEn;
    }
}
