package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.ShiftSwapRequestEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftSwapRequestRepository extends JpaRepository<ShiftSwapRequestEntity, Long> {
    Page<ShiftSwapRequestEntity> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
}
