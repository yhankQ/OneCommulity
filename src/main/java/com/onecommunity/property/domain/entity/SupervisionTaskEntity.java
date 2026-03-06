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
@Table(name = "supervision_task")
public class SupervisionTaskEntity extends BaseEntity {

    @Column(name = "source_work_order_id", nullable = false)
    private Long sourceWorkOrderId;

    @Column(name = "trigger_type", nullable = false, length = 32)
    private String triggerType;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(name = "due_at", nullable = false)
    private Instant dueAt;

    @Column(name = "result_text", columnDefinition = "TEXT")
    private String resultText;

    @Column(name = "status", nullable = false, length = 32)
    private String status;
}
