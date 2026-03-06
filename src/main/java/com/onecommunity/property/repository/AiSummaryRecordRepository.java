package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.AiSummaryRecordEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiSummaryRecordRepository extends JpaRepository<AiSummaryRecordEntity, Long> {

    Page<AiSummaryRecordEntity> findByModuleCodeOrderByCreatedAtDesc(String moduleCode, Pageable pageable);

    Page<AiSummaryRecordEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
