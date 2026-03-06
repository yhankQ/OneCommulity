package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.RevenueResourcePointEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RevenueResourcePointRepository extends JpaRepository<RevenueResourcePointEntity, Long>, JpaSpecificationExecutor<RevenueResourcePointEntity> {

    Optional<RevenueResourcePointEntity> findByPointCode(String pointCode);

    long countByProjectId(Long projectId);
}
