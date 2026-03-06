package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.AuditRiskAlertResponse;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.domain.entity.AuditEventEntity;
import com.onecommunity.property.domain.entity.AuditRiskAlertEntity;
import com.onecommunity.property.repository.AuditEventRepository;
import com.onecommunity.property.repository.AuditRiskAlertRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditRiskService {

    private final AuditRiskAlertRepository auditRiskAlertRepository;
    private final AuditEventRepository auditEventRepository;

    public AuditRiskService(AuditRiskAlertRepository auditRiskAlertRepository, AuditEventRepository auditEventRepository) {
        this.auditRiskAlertRepository = auditRiskAlertRepository;
        this.auditEventRepository = auditEventRepository;
    }

    @Transactional
    public void createAlert(String ruleCode, String riskLevel, Long auditEventId, String note) {
        AuditRiskAlertEntity entity = new AuditRiskAlertEntity();
        entity.setRuleCode(ruleCode);
        entity.setRiskLevel(riskLevel);
        entity.setAuditEventId(auditEventId);
        entity.setStatus("OPEN");
        entity.setNote(note);
        auditRiskAlertRepository.save(entity);
    }

    @Transactional
    public void evaluateForAuditEvent(AuditEventEntity event, int impactCount) {
        if (event == null) {
            return;
        }
        int hour = event.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).getHour();
        if (hour < 6 && isHighRiskAction(event.getAction())) {
            createAlert("NIGHT_HIGH_RISK_OP", "HIGH", event.getId(), "00:00-06:00高危操作");
        }
        if ("BATCH".equalsIgnoreCase(event.getAction()) && impactCount >= 20) {
            createAlert("BATCH_HIGH_VOLUME", "HIGH", event.getId(), "批量操作数量超过20");
        }
        if (event.getActorId() != null && isSensitiveUpdateAction(event.getAction())) {
            long sensitiveCount = auditEventRepository.countByActorIdAndActionAndCreatedAtAfter(event.getActorId(),
                event.getAction(), Instant.now().minusSeconds(10 * 60));
            if (sensitiveCount >= 10) {
                createAlert("FREQUENT_SENSITIVE_UPDATE", "MEDIUM", event.getId(), "同操作者10分钟内敏感更新超过10次");
            }
        }
    }

    public PagedResponse<AuditRiskAlertResponse> list(String status, String ruleCode, String riskLevel, Instant from,
        Instant to, int page, int size) {
        int safeSize = Math.max(1, Math.min(size, 200));
        Page<AuditRiskAlertEntity> result = auditRiskAlertRepository.findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!isBlank(status)) {
                predicates.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            }
            if (!isBlank(ruleCode)) {
                predicates.add(cb.equal(root.get("ruleCode"), ruleCode.trim().toUpperCase()));
            }
            if (!isBlank(riskLevel)) {
                predicates.add(cb.equal(root.get("riskLevel"), riskLevel.trim().toUpperCase()));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        }, PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<AuditRiskAlertResponse> rows = result.getContent().stream().map(this::toResponse).toList();
        return PagedResponse.of(rows, page, safeSize, result.getTotalElements());
    }

    @Transactional
    public AuditRiskAlertResponse updateStatus(Long id, String status, Long handlerId, String note) {
        AuditRiskAlertEntity entity = auditRiskAlertRepository.findById(id)
            .orElseThrow(() -> new BizException("AUDIT_RISK_ALERT_NOT_FOUND", "risk alert not found"));
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!List.of("OPEN", "IGNORED", "RESOLVED").contains(normalized)) {
            throw new BizException("AUDIT_RISK_ALERT_STATUS_INVALID", "status must be OPEN/IGNORED/RESOLVED");
        }
        entity.setStatus(normalized);
        entity.setHandlerId(handlerId);
        entity.setNote(note);
        if ("RESOLVED".equals(normalized)) {
            entity.setResolvedAt(Instant.now());
        }
        return toResponse(auditRiskAlertRepository.save(entity));
    }

    private boolean isHighRiskAction(String action) {
        if (action == null) {
            return false;
        }
        String normalized = action.trim().toUpperCase();
        return List.of("DELETE", "RESET_PASSWORD", "BATCH_STATUS_CHANGE").contains(normalized);
    }

    private boolean isSensitiveUpdateAction(String action) {
        if (action == null) {
            return false;
        }
        String normalized = action.trim().toUpperCase();
        return List.of("UPDATE", "STATUS_CHANGE", "RESET_PASSWORD").contains(normalized);
    }

    private AuditRiskAlertResponse toResponse(AuditRiskAlertEntity entity) {
        AuditRiskAlertResponse response = new AuditRiskAlertResponse();
        response.setId(entity.getId());
        response.setRuleCode(entity.getRuleCode());
        response.setRiskLevel(entity.getRiskLevel());
        response.setAuditEventId(entity.getAuditEventId());
        response.setStatus(entity.getStatus());
        response.setHandlerId(entity.getHandlerId());
        response.setResolvedAt(entity.getResolvedAt());
        response.setNote(entity.getNote());
        response.setCreatedAt(entity.getCreatedAt());
        return response;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
