package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.AuditEventEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AuditEventRepository extends JpaRepository<AuditEventEntity, Long>, JpaSpecificationExecutor<AuditEventEntity> {

    Page<AuditEventEntity> findAll(Specification<AuditEventEntity> spec, Pageable pageable);

    long countByCreatedAtBetween(Instant from, Instant to);

    long countByResultAndCreatedAtBetween(String result, Instant from, Instant to);

    long countByRiskLevelInAndCreatedAtBetween(Iterable<String> riskLevels, Instant from, Instant to);

    List<AuditEventEntity> findByCreatedAtBetween(Instant from, Instant to);

    long countByActionInAndCreatedAtBetween(Collection<String> actions, Instant from, Instant to);

    long countByActorIdAndActionAndCreatedAtAfter(Long actorId, String action, Instant from);
}
