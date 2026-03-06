package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.WorkOrderEvalTagEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderEvalTagRepository extends JpaRepository<WorkOrderEvalTagEntity, Long> {

    List<WorkOrderEvalTagEntity> findByEnabledOrderBySortNoAscCreatedAtAsc(boolean enabled);

    List<WorkOrderEvalTagEntity> findAllByOrderBySortNoAscCreatedAtAsc();

    Optional<WorkOrderEvalTagEntity> findByTagCode(String tagCode);
}
