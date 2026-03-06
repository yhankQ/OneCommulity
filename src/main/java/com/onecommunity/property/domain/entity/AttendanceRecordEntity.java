package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_attendance_record")
public class AttendanceRecordEntity extends BaseEntity {

    @Column(name = "staff_id", nullable = false)
    private Long staffId;

    @Column(name = "schedule_id")
    private Long scheduleId;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Column(name = "check_in_at")
    private Instant checkInAt;

    @Column(name = "check_out_at")
    private Instant checkOutAt;

    @Column(name = "check_in_location", length = 128)
    private String checkInLocation;

    @Column(name = "check_out_location", length = 128)
    private String checkOutLocation;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "NORMAL";

    @Column(name = "abnormal_reason", length = 128)
    private String abnormalReason;

    @Column(name = "work_minutes", nullable = false)
    private int workMinutes = 0;

    @Column(name = "overtime_minutes", nullable = false)
    private int overtimeMinutes = 0;
}
