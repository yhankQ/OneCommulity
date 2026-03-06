package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_shift_definition")
public class ShiftDefinitionEntity extends BaseEntity {

    @Column(name = "shift_code", nullable = false, length = 32)
    private String shiftCode;

    @Column(name = "shift_name", nullable = false, length = 64)
    private String shiftName;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Column(name = "is_rest_day", nullable = false)
    private boolean restDay;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "sort_no", nullable = false)
    private int sortNo = 0;
}
