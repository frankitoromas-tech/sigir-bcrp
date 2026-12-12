package pe.gob.bcrp.sigir.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import pe.gob.bcrp.sigir.domain.entity.AuditEvent;
import pe.gob.bcrp.sigir.service.audit.AuditEventFilter;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long>, JpaSpecificationExecutor<AuditEvent> {

    default Page<AuditEvent> findByFilter(AuditEventFilter filter, Pageable pageable) {
        return findAll(specification(filter), pageable);
    }

    private Specification<AuditEvent> specification(AuditEventFilter filter) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.desde() != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                        root.get("occurredAt"), filter.desde()));
            }
            if (filter.hasta() != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(
                        root.get("occurredAt"), filter.hasta()));
            }
            if (filter.actor() != null && !filter.actor().isBlank()) {
                String actor = filter.actor().toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\")
                        .replace("%", "\\%")
                        .replace("_", "\\_");
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("actorIdentifier")),
                        "%" + actor + "%",
                        '\\'));
            }
            if (filter.tipo() != null) {
                predicates.add(criteriaBuilder.equal(root.get("eventType"), filter.tipo()));
            }
            if (filter.resultado() != null) {
                predicates.add(criteriaBuilder.equal(root.get("outcome"), filter.resultado()));
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
