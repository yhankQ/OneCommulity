package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.OwnerFeedbackTypeConfigEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OwnerFeedbackTypeConfigRepository extends JpaRepository<OwnerFeedbackTypeConfigEntity, Long> {

    List<OwnerFeedbackTypeConfigEntity> findByEnabledOrderBySortNoAscCreatedAtAsc(boolean enabled);

    List<OwnerFeedbackTypeConfigEntity> findAllByOrderBySortNoAscCreatedAtAsc();

    Optional<OwnerFeedbackTypeConfigEntity> findByTypeCodeAndSubTypeCode(String typeCode, String subTypeCode);
}

