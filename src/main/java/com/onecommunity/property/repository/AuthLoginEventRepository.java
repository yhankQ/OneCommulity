package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.AuthLoginEventEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AuthLoginEventRepository extends JpaRepository<AuthLoginEventEntity, Long>, JpaSpecificationExecutor<AuthLoginEventEntity> {

    Page<AuthLoginEventEntity> findAll(Specification<AuthLoginEventEntity> spec, Pageable pageable);

    long countByResultAndCreatedAtBetween(String result, Instant from, Instant to);

    long countByMobileAndResultAndCreatedAtAfter(String mobile, String result, Instant from);

    List<AuthLoginEventEntity> findTop20ByUserIdAndResultOrderByCreatedAtDesc(Long userId, String result);

    List<AuthLoginEventEntity> findByUserIdAndResultAndCreatedAtAfterOrderByCreatedAtDesc(Long userId, String result, Instant from);

    List<AuthLoginEventEntity> findByCreatedAtBetween(Instant from, Instant to);
}
