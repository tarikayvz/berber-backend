package com.berberapp.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.UUID;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.berberapp.dto.AuditLogResponse;
import com.berberapp.dto.AuditLogPageResponse;
import com.berberapp.entity.AuditLog;
import com.berberapp.enums.AuditAction;
import com.berberapp.enums.AuditOutcome;
import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.repository.AuditLogRepository;

@Service
@Transactional(readOnly = true)
public class AuditLogQueryService {
    private final AuditLogRepository repository;
    public AuditLogQueryService(AuditLogRepository repository) { this.repository = repository; }

    public AuditLogPageResponse search(Long actorUserId, String actorRole, AuditAction action,
            AuditOutcome outcome, String targetType, Long targetId, UUID requestId,
            Instant startDate, Instant endDate, int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > 100000)
            throw invalid("Gecersiz sayfalama parametresi");
        if ((actorUserId != null && actorUserId <= 0) || (targetId != null && targetId <= 0))
            throw invalid("ID pozitif olmalidir");
        if (startDate != null && endDate != null && !startDate.isBefore(endDate))
            throw invalid("Baslangic tarihi bitis tarihinden once olmalidir");
        validateCode(actorRole, 30);
        validateCode(targetType, 50);
        Specification<AuditLog> spec = (root, query, cb) -> {
            var predicates = new ArrayList<Predicate>();
            if (actorUserId != null) predicates.add(cb.equal(root.get("actorUserId"), actorUserId));
            if (actorRole != null) predicates.add(cb.equal(root.get("actorRole"), actorRole));
            if (action != null) predicates.add(cb.equal(root.get("action"), action));
            if (outcome != null) predicates.add(cb.equal(root.get("outcome"), outcome));
            if (targetType != null) predicates.add(cb.equal(root.get("targetType"), targetType));
            if (targetId != null) predicates.add(cb.equal(root.get("targetId"), targetId));
            if (requestId != null) predicates.add(cb.equal(root.get("requestId"), requestId.toString()));
            if (startDate != null) predicates.add(cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), startDate));
            if (endDate != null) predicates.add(cb.lessThan(root.<Instant>get("createdAt"), endDate));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return new AuditLogPageResponse(repository.findAll(spec, PageRequest.of(page, size,
            Sort.by(Sort.Direction.DESC, "createdAt", "id"))).map(AuditLogResponse::new));
    }

    public AuditLogResponse getById(Long id) {
        if (id == null || id <= 0) throw invalid("ID pozitif olmalidir");
        return repository.findById(id).map(AuditLogResponse::new).orElseThrow(() ->
            new ResourceNotFoundException("AUDIT_LOG_NOT_FOUND", "Audit kaydi bulunamadi"));
    }
    private void validateCode(String value, int max) {
        if (value != null && (value.length() > max || !value.matches("[A-Z][A-Z0-9_]*")))
            throw invalid("Gecersiz audit filtre kodu");
    }
    private BadRequestException invalid(String message) {
        return new BadRequestException("INVALID_AUDIT_FILTER", message);
    }
}
