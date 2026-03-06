package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.OwnerFeedbackProcessConfigEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OwnerFeedbackProcessConfigRepository extends JpaRepository<OwnerFeedbackProcessConfigEntity, Long> {

    Optional<OwnerFeedbackProcessConfigEntity> findByTypeCode(String typeCode);
}

