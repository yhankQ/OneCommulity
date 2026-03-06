package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.LeaveRequestEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequestEntity, Long>,
    JpaSpecificationExecutor<LeaveRequestEntity> {
    List<LeaveRequestEntity> findByStartAtBetweenOrderByCreatedAtDesc(Instant from, Instant to);
    List<LeaveRequestEntity> findByStaffIdAndStartAtBetweenOrderByCreatedAtDesc(Long staffId, Instant from, Instant to);
}
