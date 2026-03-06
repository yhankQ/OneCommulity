package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_schedule_rule")
public class ScheduleRuleEntity extends BaseEntity {

    @Column(name = "max_weekly_minutes", nullable = false)
    private int maxWeeklyMinutes = 2400;

    @Column(name = "max_consecutive_work_days", nullable = false)
    private int maxConsecutiveWorkDays = 6;

    @Column(name = "min_shift_interval_minutes", nullable = false)
    private int minShiftIntervalMinutes = 480;

    @Column(name = "allow_holiday_auto_skip", nullable = false)
    private boolean allowHolidayAutoSkip = true;
}
