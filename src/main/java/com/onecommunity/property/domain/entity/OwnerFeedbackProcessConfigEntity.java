package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "owner_feedback_process_config")
public class OwnerFeedbackProcessConfigEntity extends BaseEntity {

    @Column(name = "type_code", nullable = false, unique = true, length = 16)
    private String typeCode;

    @Column(name = "limit_hours", nullable = false)
    private Integer limitHours = 24;

    @Column(name = "urge_max_count", nullable = false)
    private Integer urgeMaxCount = 10;

    @Column(name = "overtime_auto_remind", nullable = false)
    private boolean overtimeAutoRemind = true;

    @Column(name = "overtime_auto_escalate", nullable = false)
    private boolean overtimeAutoEscalate;
}

