package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.StaffScheduleEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffScheduleRepository extends JpaRepository<StaffScheduleEntity, Long> {
    List<StaffScheduleEntity> findByScheduleDateBetweenOrderByScheduleDateAsc(LocalDate from, LocalDate to);
    List<StaffScheduleEntity> findByStaffIdAndScheduleDateBetweenOrderByScheduleDateAsc(Long staffId, LocalDate from, LocalDate to);
    Optional<StaffScheduleEntity> findByStaffIdAndScheduleDate(Long staffId, LocalDate scheduleDate);
    long countByStaffIdAndScheduleDateBetweenAndShiftIdNot(Long staffId, LocalDate from, LocalDate to, Long restShiftId);
    long countByShiftId(Long shiftId);
}
