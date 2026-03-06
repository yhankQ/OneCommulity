package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.RevenueContractEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RevenueContractRepository extends JpaRepository<RevenueContractEntity, Long>, JpaSpecificationExecutor<RevenueContractEntity> {

    Optional<RevenueContractEntity> findByContractNo(String contractNo);

    long countByProjectId(Long projectId);

    long countByResourcePointId(Long resourcePointId);
}
