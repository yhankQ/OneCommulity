package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.RevenueProjectEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RevenueProjectRepository extends JpaRepository<RevenueProjectEntity, Long>, JpaSpecificationExecutor<RevenueProjectEntity> {
}
