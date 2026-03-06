package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.ShiftDefinitionEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftDefinitionRepository extends JpaRepository<ShiftDefinitionEntity, Long> {
    List<ShiftDefinitionEntity> findAllByOrderBySortNoAscCreatedAtAsc();
    Optional<ShiftDefinitionEntity> findByShiftCode(String shiftCode);
}
