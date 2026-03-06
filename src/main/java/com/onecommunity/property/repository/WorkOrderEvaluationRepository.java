package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.WorkOrderEvaluationEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkOrderEvaluationRepository extends JpaRepository<WorkOrderEvaluationEntity, Long> {

    Optional<WorkOrderEvaluationEntity> findByWorkOrderId(Long workOrderId);

    void deleteByWorkOrderId(Long workOrderId);

    List<WorkOrderEvaluationEntity> findByStaffIdInAndCreatedAtBetween(Collection<Long> staffIds, Instant from, Instant to);

    List<WorkOrderEvaluationEntity> findByCreatedAtBetween(Instant from, Instant to);

    @Query("SELECT e FROM WorkOrderEvaluationEntity e WHERE e.staffId IS NOT NULL " +
           "AND e.createdAt >= :from AND e.createdAt <= :to " +
           "AND (:staffId IS NULL OR e.staffId = :staffId)")
    List<WorkOrderEvaluationEntity> queryForRanking(@Param("from") Instant from,
                                                    @Param("to") Instant to,
                                                    @Param("staffId") Long staffId);
}
