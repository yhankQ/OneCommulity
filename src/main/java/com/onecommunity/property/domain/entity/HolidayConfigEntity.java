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
@Table(name = "oc_holiday_config")
public class HolidayConfigEntity extends BaseEntity {

    @Column(name = "holiday_date", nullable = false)
    private LocalDate holidayDate;

    @Column(name = "holiday_name", nullable = false, length = 64)
    private String holidayName;

    @Column(name = "holiday_type", nullable = false, length = 32)
    private String holidayType = "STATUTORY";

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;
}
