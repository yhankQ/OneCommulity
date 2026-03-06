package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.ShiftTemplateEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftTemplateRepository extends JpaRepository<ShiftTemplateEntity, Long> {
    List<ShiftTemplateEntity> findAllByOrderByCreatedAtDesc();
}
