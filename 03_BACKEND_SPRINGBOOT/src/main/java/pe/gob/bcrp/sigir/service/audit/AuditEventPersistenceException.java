package pe.gob.bcrp.sigir.service.audit;

public class AuditEventPersistenceException extends RuntimeException {

    public AuditEventPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
