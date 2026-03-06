package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.AttendanceRecordEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecordEntity, Long>,
    JpaSpecificationExecutor<AttendanceRecordEntity> {
    Optional<AttendanceRecordEntity> findByStaffIdAndAttendanceDate(Long staffId, LocalDate attendanceDate);
    List<AttendanceRecordEntity> findByAttendanceDateBetweenOrderByAttendanceDateAsc(LocalDate from, LocalDate to);
    List<AttendanceRecordEntity> findByStaffIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(Long staffId, LocalDate from, LocalDate to);
}
