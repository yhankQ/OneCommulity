package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.PerfApiLogEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PerfApiLogRepository extends JpaRepository<PerfApiLogEntity, Long> {

    List<PerfApiLogEntity> findByCreatedAtAfterOrderByCreatedAtDesc(Instant from);

    List<PerfApiLogEntity> findByCreatedAtAfterOrderByCreatedAtAsc(Instant from);

    long countByCreatedAtAfter(Instant from);

    long countByCreatedAtAfterAndSuccessFalse(Instant from);

    @Query("SELECT p.requestPath, p.requestMethod, COUNT(p.id), AVG(p.durationMs), MAX(p.durationMs) " +
        "FROM PerfApiLogEntity p WHERE p.createdAt >= ?1 GROUP BY p.requestPath, p.requestMethod")
    List<Object[]> aggregateApiByPath(Instant from);

    @Query("SELECT p FROM PerfApiLogEntity p WHERE p.createdAt >= ?1 AND p.durationMs >= ?2 ORDER BY p.durationMs DESC")
    List<PerfApiLogEntity> findSlowApis(Instant from, long threshold);
}
