package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_staff_schedule")
public class StaffScheduleEntity extends BaseEntity {

    @Column(name = "staff_id", nullable = false)
    private Long staffId;

    @Column(name = "schedule_date", nullable = false)
    private LocalDate scheduleDate;

    @Column(name = "shift_id", nullable = false)
    private Long shiftId;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "PUBLISHED";

    @Column(name = "locked", nullable = false)
    private boolean locked = false;

    @Column(name = "lock_reason", length = 128)
    private String lockReason;

    @Column(name = "overtime_minutes", nullable = false)
    private int overtimeMinutes = 0;

    @Column(name = "note_text", length = 256)
    private String noteText;

    @Column(name = "assigned_by")
    private Long assignedBy;
}
