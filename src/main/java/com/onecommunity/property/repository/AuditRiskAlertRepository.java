package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.AuditRiskAlertEntity;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AuditRiskAlertRepository extends JpaRepository<AuditRiskAlertEntity, Long>, JpaSpecificationExecutor<AuditRiskAlertEntity> {

    Page<AuditRiskAlertEntity> findAll(Specification<AuditRiskAlertEntity> spec, Pageable pageable);

    long countByStatusAndCreatedAtBetween(String status, Instant from, Instant to);
}
