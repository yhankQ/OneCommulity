package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.HolidayConfigEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HolidayConfigRepository extends JpaRepository<HolidayConfigEntity, Long> {
    List<HolidayConfigEntity> findByHolidayDateBetweenOrderByHolidayDateAsc(LocalDate from, LocalDate to);
    boolean existsByHolidayDateAndEnabled(LocalDate holidayDate, boolean enabled);
}
