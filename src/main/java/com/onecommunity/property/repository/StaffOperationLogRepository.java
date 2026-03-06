package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.StaffOperationLogEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffOperationLogRepository extends JpaRepository<StaffOperationLogEntity, Long> {

    Page<StaffOperationLogEntity> findByStaffIdOrderByCreatedAtDesc(Long staffId, Pageable pageable);

    Page<StaffOperationLogEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
