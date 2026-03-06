package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.RevenueReceiptEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RevenueReceiptRepository extends JpaRepository<RevenueReceiptEntity, Long>, JpaSpecificationExecutor<RevenueReceiptEntity> {

    List<RevenueReceiptEntity> findByReceivableIdOrderByReceiptDateAscIdAsc(Long receivableId);

    List<RevenueReceiptEntity> findByContractIdOrderByReceiptDateDescIdDesc(Long contractId);
}
