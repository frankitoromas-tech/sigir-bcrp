package pe.gob.bcrp.sigir.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import pe.gob.bcrp.sigir.SigirApplication;
import pe.gob.bcrp.sigir.domain.entity.AuditEvent;
import pe.gob.bcrp.sigir.domain.entity.EntidadFinanciera;
import pe.gob.bcrp.sigir.domain.entity.SolicitudUsuario;
import pe.gob.bcrp.sigir.domain.entity.UsuarioApp;
import pe.gob.bcrp.sigir.domain.enums.RolUsuario;
import pe.gob.bcrp.sigir.repository.AuditEventRepository;
import pe.gob.bcrp.sigir.repository.EntidadFinancieraRepository;
import pe.gob.bcrp.sigir.repository.SolicitudUsuarioRepository;
import pe.gob.bcrp.sigir.repository.UsuarioAppRepository;
import pe.gob.bcrp.sigir.service.audit.AuditActor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(
        classes = SigirApplication.class,
        properties = {
                "SIGIR_BOOTSTRAP_ADMIN_EMAIL=integration-admin@example.test",
                "SIGIR_BOOTSTRAP_ADMIN_PASSWORD=integration-test-password"
        })
class AuditEventTransactionTest {

    @Autowired
    private EntidadFinancieraService entidadFinancieraService;

    @Autowired
    private EntidadFinancieraRepository entidadFinancieraRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private SolicitudUsuarioService solicitudUsuarioService;
    @Autowired
    private SolicitudUsuarioRepository solicitudUsuarioRepository;
    @Autowired
    private UsuarioAppRepository usuarioAppRepository;

    @Autowired
    private AutenticacionService autenticacionService;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private AuditEventRepository auditEventRepository;

    @Test
    void auditPersistenceFailureRollsBackEntityCreation() {
        String codigoBcrp = "ROLLBACK01";
        when(auditEventRepository.saveAndFlush(any(AuditEvent.class)))
                .thenThrow(new IllegalStateException("Audit persistence failed"));
        EntidadFinanciera nuevaEntidad = EntidadFinanciera.builder()
                .codigoBcrp(codigoBcrp)
                .razonSocial("Entidad de prueba")
                .nombreComercial("Entidad prueba")
                .canalInteroperable("BILLETERA_MOVIL")
                .build();

        assertThrows(IllegalStateException.class, () -> entidadFinancieraService.guardar(
                nuevaEntidad, new AuditActor("admin@example.test", "ADMIN")));

        Boolean entityExists = new TransactionTemplate(transactionManager)
                .execute(status -> entidadFinancieraRepository.findByCodigoBcrp(codigoBcrp).isPresent());
        assertFalse(entityExists);
    }

    @Test
    void auditPersistenceFailureRollsBackApprovalAndKeepsRequestPending() {
        String email = "approval-rollback@example.test";
        Long id = solicitudUsuarioRepository.saveAndFlush(
                new SolicitudUsuario(email, "Cuenta de prueba", "test-hash")).getId();
        when(auditEventRepository.saveAndFlush(any(AuditEvent.class)))
                .thenThrow(new IllegalStateException("Audit persistence failed"));

        assertThrows(IllegalStateException.class, () -> solicitudUsuarioService.aprobar(
                id, RolUsuario.OPERADOR, "integration-admin@example.test", "ADMIN"));

        assertTrue(solicitudUsuarioRepository.findById(id).isPresent());
        assertFalse(usuarioAppRepository.existsByEmail(email));
    }

    @Test
    void auditPersistenceFailurePreservesThePasswordAndForcedChangeInTheDatabase() {
        UsuarioApp original = new UsuarioApp("password-rollback@example.test", "Cuenta de prueba",
                passwordEncoder.encode("temporary-password"), RolUsuario.OPERADOR);
        original.setDebeCambiarPassword(true);
        Long id = usuarioAppRepository.saveAndFlush(original).getId();
        when(auditEventRepository.saveAndFlush(any(AuditEvent.class)))
                .thenThrow(new IllegalStateException("Audit persistence failed"));

        assertThrows(IllegalStateException.class, () -> autenticacionService.cambiarPassword(
                id, "temporary-password", "replacement-password"));

        UsuarioApp conservada = usuarioAppRepository.findById(id).orElseThrow();
        assertTrue(conservada.isDebeCambiarPassword());
        assertTrue(passwordEncoder.matches("temporary-password", conservada.getPasswordHash()));
    }
}
