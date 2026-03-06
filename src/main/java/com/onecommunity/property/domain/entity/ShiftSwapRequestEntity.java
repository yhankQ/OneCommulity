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
@Table(name = "oc_shift_swap_request")
public class ShiftSwapRequestEntity extends BaseEntity {

    @Column(name = "from_staff_id", nullable = false)
    private Long fromStaffId;

    @Column(name = "to_staff_id", nullable = false)
    private Long toStaffId;

    @Column(name = "from_schedule_id", nullable = false)
    private Long fromScheduleId;

    @Column(name = "to_schedule_id", nullable = false)
    private Long toScheduleId;

    @Column(name = "reason_text", length = 256)
    private String reasonText;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "PENDING";

    @Column(name = "reviewer_id")
    private Long reviewerId;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;
}
