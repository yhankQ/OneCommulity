package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.OwnerFeedbackEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface OwnerFeedbackRepository extends JpaRepository<OwnerFeedbackEntity, Long>, JpaSpecificationExecutor<OwnerFeedbackEntity> {

    Optional<OwnerFeedbackEntity> findByIdAndOwnerId(Long id, Long ownerId);

    List<OwnerFeedbackEntity> findByOwnerId(Long ownerId);

    long deleteByOwnerId(Long ownerId);
}
