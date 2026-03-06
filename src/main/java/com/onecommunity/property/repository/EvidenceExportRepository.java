package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.EvidenceExportEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvidenceExportRepository extends JpaRepository<EvidenceExportEntity, Long> {

    List<EvidenceExportEntity> findByWorkOrderIdOrderByCreatedAtDesc(Long workOrderId);

    Optional<EvidenceExportEntity> findByIdAndWorkOrderId(Long id, Long workOrderId);

    void deleteByWorkOrderId(Long workOrderId);
}
