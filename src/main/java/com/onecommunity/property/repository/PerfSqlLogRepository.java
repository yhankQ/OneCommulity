package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.PerfSqlLogEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PerfSqlLogRepository extends JpaRepository<PerfSqlLogEntity, Long> {

    List<PerfSqlLogEntity> findByCreatedAtAfterOrderByCreatedAtAsc(Instant from);

    @Query("SELECT p.sqlTemplate, COUNT(p.id), AVG(p.elapsedMs), MAX(p.elapsedMs) " +
        "FROM PerfSqlLogEntity p WHERE p.createdAt >= ?1 GROUP BY p.sqlTemplate")
    List<Object[]> aggregateSqlByTemplate(Instant from);

    @Query("SELECT p FROM PerfSqlLogEntity p WHERE p.createdAt >= ?1 AND p.elapsedMs >= ?2 ORDER BY p.elapsedMs DESC")
    List<PerfSqlLogEntity> findSlowSql(Instant from, long threshold);
}
