package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.RevenueReceivableEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RevenueReceivableRepository extends JpaRepository<RevenueReceivableEntity, Long>, JpaSpecificationExecutor<RevenueReceivableEntity> {

    Optional<RevenueReceivableEntity> findByContractIdAndPeriodYearAndPeriodMonth(Long contractId, int periodYear, int periodMonth);

    List<RevenueReceivableEntity> findByContractIdOrderByPeriodYearAscPeriodMonthAsc(Long contractId);
}
