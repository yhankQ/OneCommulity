package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.WorkOrderEvalTagRelEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderEvalTagRelRepository extends JpaRepository<WorkOrderEvalTagRelEntity, Long> {

    List<WorkOrderEvalTagRelEntity> findByEvaluationId(Long evaluationId);

    List<WorkOrderEvalTagRelEntity> findByEvaluationIdIn(Collection<Long> evaluationIds);

    void deleteByEvaluationId(Long evaluationId);
}
