package com.onecommunity.property.domain.entity;

import com.onecommunity.property.domain.model.WorkOrderCategory;
import com.onecommunity.property.domain.model.WorkOrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "work_order")
public class WorkOrderEntity extends BaseEntity {

    @Column(name = "code", nullable = false, unique = true, length = 64)
    private String code;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(name = "house_id")
    private Long houseId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 16)
    private WorkOrderCategory category;

    @Column(name = "content_text", nullable = false, columnDefinition = "TEXT")
    private String contentText;

    @Column(name = "location_text", length = 128)
    private String locationText;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private WorkOrderStatus status;

    @Column(name = "accepted_by")
    private Long acceptedBy;

    @Column(name = "assigned_by")
    private Long assignedBy;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "completed_by")
    private Long completedBy;
}
