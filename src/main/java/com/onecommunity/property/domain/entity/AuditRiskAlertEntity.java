package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "audit_risk_alert")
public class AuditRiskAlertEntity extends BaseEntity {

    @Column(name = "rule_code", nullable = false, length = 64)
    private String ruleCode;

    @Column(name = "risk_level", nullable = false, length = 16)
    private String riskLevel;

    @Column(name = "audit_event_id")
    private Long auditEventId;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "OPEN";

    @Column(name = "handler_id")
    private Long handlerId;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "note", length = 512)
    private String note;
}
